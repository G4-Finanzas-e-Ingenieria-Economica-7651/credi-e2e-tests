import csv
from dataclasses import dataclass
from datetime import date, datetime, timedelta
from decimal import Decimal
import io
import json
import os
from pathlib import Path
import secrets
import subprocess
from urllib.parse import parse_qs, urlsplit
from uuid import NAMESPACE_URL, uuid5

from financial_parity import ROOT, SEED, collect, cycle, scenarios, simulate

ORIGIN = 'http://localhost:4200'
COMPOSE = ('docker', 'compose', '-p', 'credi-financial-qa')
STORE_USER = 'admin@donjose.pe'
D = Decimal


def log(event, **details):
    print(json.dumps(dict(event=event, seed=SEED, **details)), flush=True)


def equal(field, actual, expected):
    if actual != expected:
        raise AssertionError(f'{field}: expected={expected!r}, actual={actual!r}')


def decimal_equal(field, actual, expected):
    equal(field, D(str(actual)), D(str(expected)))


def decode(response):
    return json.loads(response.text(), parse_float=D)


def endpoint(response, method, route):
    return response.request.method == method and urlsplit(response.url).path == '/api/store/' + route


def simulation_payload(case, clients):
    kind, period, days, rate = case['comp']
    return dict(clientId=clients[case['currency']].customer, amount=case['amount'], installments=case['n'],
                purchaseDateTime=case['purchase'], cutoffDay=case['cutoffDay'], cutoffTime=case['cutoffTime'],
                paymentDay=case['paymentDay'], applyGracePeriod=case['grace'],
                overrideRate=dict(tipo=kind, periodo=period, capitalizacionDias=days, tasa=rate))


def verify_schedule(case, response, expected, label):
    for field in ('capitalizedPrincipal', 'constantInstallment', 'totalInterest', 'totalPayable'):
        decimal_equal(f'{label}.{field}', response[field], expected[field])
    for field in ('firstPaymentDate', 'graceDays'):
        equal(f'{label}.{field}', response[field], expected[field])
    equal(f'{label}.cutOffDateTime', datetime.fromisoformat(response['cutOffDateTime']),
          datetime.fromisoformat(expected['cutoff']))
    equal(f'{label}.currency', response['currency'], case['currency'])
    for field in ('tea', 'tem', 'tcea'):
        equal(f'{label}.displayRates.{field}', response['displayRates'][field], expected[field])
    principal = f"{D(case['amount']):.2f}"
    if case['grace']:
        formula = f"P' = {principal} * (1 + TED)^{expected['graceDays']} = {expected['capitalizedPrincipal']}"
    else:
        formula = f'P = {principal} (sin gracia)'
    equal(f'{label}.formulaSummary', response['formulaSummary'],
          f"{formula} · TEM = {expected['tem']} % · R = {expected['constantInstallment']}")
    decimal_equal(f'{label}.tcea', response['tcea'], expected['tceaStored'])
    equal(f'{label}.schedule length', len(response['schedule']), len(expected['rows']))
    for i, (row, wanted) in enumerate(zip(response['schedule'], expected['rows'])):
        row_context = f'{label}.row[{i}]'
        equal(row_context + '.period', row['period'], i if case['grace'] else i + 1)
        equal(row_context + '.date', row['dueDate'], wanted[0])
        equal(row_context + '.grace', row['isGrace'], wanted[1])
        for field, amount in zip(('interest', 'amortization', 'payment', 'balance'), wanted[2:]):
            decimal_equal(row_context + '.' + field, row[field], amount)
    decimal_equal(f'{label}.final balance', response['schedule'][-1]['balance'], '0.00')


def verify_simulations(qa, clients):
    cases = list(scenarios(100))
    runner = Path(__file__).with_name('financial_node.cjs')
    node_output = subprocess.check_output(['node', str(runner)], input=json.dumps(cases), encoding='utf-8')
    results = json.loads(node_output, parse_float=D)
    for case, node_result in zip(cases, results, strict=True):
        try:
            expected = simulate(case)
            response = qa.request('POST', 'simulations/installments', data=simulation_payload(case, clients))
            verify_schedule(case, response, expected, 'Java')
            verify_schedule(case, node_result, expected, 'TypeScript')
        except Exception as error:
            raise AssertionError(f'seed={SEED} input={json.dumps(case)} {error}') from error
    log('simulations', passed=len(cases), discrepancy_count=0)


@dataclass
class Fixture:
    case: dict
    series: str
    number: int

    def identifier(self, entity):
        return str(uuid5(NAMESPACE_URL, f'credi-financial-qa/{self.series}/{self.number}/{entity}'))

    @property
    def customer(self):
        return self.identifier('customer')

    @property
    def condition(self):
        return self.identifier('condition')

    @property
    def purchase_id(self):
        return self.identifier('purchase')

    @property
    def currency(self):
        return self.case['currency']

    @property
    def ticket(self):
        return f'QA-{self.series}-{self.number:02}'


def copy_rows(table, columns, rows):
    stream = io.StringIO()
    csv.writer(stream, lineterminator='\n').writerows(rows)
    return f'COPY {table} ({", ".join(columns)}) FROM STDIN WITH (FORMAT csv);\n' + stream.getvalue() + '\\.\n'


def seed_history(fixtures, session):
    clients, conditions, purchases = [], [], []
    for fixture in fixtures:
        case = fixture.case
        created = (datetime.fromisoformat(case['purchase']) - timedelta(days=1)).isoformat()
        series_offset = {'SIM': 0, 'LATE': 100, 'EARLY': 200}[fixture.series]
        document = 78000000 + series_offset + fixture.number
        clients.append((fixture.customer, session['storeId'], fixture.ticket, 'DNI', document,
                        'Caso', fixture.ticket, '900000001', 'ACTIVO', created))
        comp_type, comp_period, comp_cap, comp_rate = case['comp']
        mora_type, mora_period, mora_cap, mora_rate = case['mora']
        conditions.append((
            fixture.condition, fixture.customer, fixture.currency, '100000.00', 12,
            case['cutoffDay'], case['cutoffTime'], case['paymentDay'],
            comp_type, comp_period, comp_rate, comp_cap if comp_type == 'NOMINAL' else None,
            mora_type, mora_period, mora_rate, mora_cap if mora_type == 'NOMINAL' else None, True, created,
        ))
        if fixture.series != 'SIM':
            purchases.append((fixture.purchase_id, fixture.customer, session['userId'], fixture.ticket,
                              'Caso de verificacion Decimal', case['purchase'], fixture.currency,
                              'PAGO_UNICO', 1, case['amount'], 'REGISTRADA', fixture.condition))

    sql = 'BEGIN;\n'
    sql += copy_rows('cliente', ('id_cliente', 'id_tienda', 'codigo_cliente', 'tipo_documento', 'numero_documento',
                                 'nombres', 'apellidos', 'telefono', 'estado', 'created_at'), clients)
    sql += copy_rows('condicion_crediticia', (
        'id_condicion', 'id_cliente', 'moneda', 'limite_credito', 'plazo_max_meses', 'dia_corte', 'hora_corte',
        'dia_pago', 'tipo_tasa_comp', 'periodo_tasa_comp', 'tasa_comp', 'capitalizacion_dias_comp',
        'tipo_tasa_mora', 'periodo_tasa_mora', 'tasa_mora', 'capitalizacion_dias_mora', 'acepta_ley_27291',
        'vigente_desde',
    ), conditions)
    sql += copy_rows('compra', ('id_compra', 'id_cliente', 'id_usuario_registro', 'codigo_ticket',
                                'descripcion_resumen', 'fecha_hora', 'moneda', 'modalidad', 'numero_cuotas',
                                'total_credito', 'estado', 'id_condicion'), purchases)
    subprocess.run((*COMPOSE, 'exec', '-T', 'postgres', 'psql', '-X', '-q', '-v', 'ON_ERROR_STOP=1',
                    '-U', 'credi', '-d', 'credi'), input=sql + 'COMMIT;\n', text=True, check=True, cwd=ROOT)


class LocalQA:
    def __init__(self, context, page, demo_key):
        self.context = context
        self.page = page
        self.demo_key = demo_key

    def sign_in(self):
        page = self.page
        page.goto(ORIGIN + '/login', wait_until='domcontentloaded')
        page.get_by_test_id('login-demo-toggle').click()
        page.get_by_test_id('demo-fill-' + STORE_USER).click()
        page.get_by_test_id('login-remember-checkbox').uncheck()
        with page.expect_response(lambda r: urlsplit(r.url).path == '/api/auth/login') as response:
            page.get_by_test_id('login-submit-btn').click()
        if not response.value.ok:
            raise AssertionError(f'Demo login returned HTTP {response.value.status}')
        session = decode(response.value)
        self.headers = {'Authorization': 'Bearer ' + session['token']}
        page.wait_for_url('**/store/clients')
        return session

    def request(self, method, route, *, data=None, status=200, params=None):
        response = self.context.request.fetch(
            ORIGIN + '/api/store/' + route, method=method, headers=self.headers, data=data, params=params)
        body = decode(response)
        if response.status != status:
            raise AssertionError(f'{method} {route}: expected HTTP {status}, got {response.status} {body}')
        return body

    def collection_screen(self, fixture, evaluation):
        page = self.page
        page.goto(ORIGIN + '/store/collections?clientId=' + fixture.customer, wait_until='domcontentloaded')
        field = page.get_by_test_id('collections-payment-date-input')
        field.fill(evaluation.isoformat())
        with page.expect_response(lambda r: endpoint(r, 'GET', 'collections/client/' + fixture.customer)
                                  and parse_qs(urlsplit(r.url).query).get('paymentDate') == [evaluation.isoformat()]):
            page.get_by_test_id('collections-recalculate-btn').click()
        return page

    def reset(self):
        response = self.context.request.post(ORIGIN + '/api/demo/reset', headers={'X-Demo-Key': self.demo_key})
        if not response.ok:
            raise AssertionError(f'Reset of isolated expo fixtures returned HTTP {response.status}')


def money_label(value, currency):
    return ('US$ ' if currency == 'USD' else 'S/ ') + format(D(value), ',.2f')


def receipt_allocation(receipt, expected, label):
    for field, value in expected.items():
        decimal_equal(f'{label}.{field}', receipt['allocation'][field], value)
    decimal_equal(label + '.remaining', receipt['remainingCutoffBalance'], '0.00')


def receivable_expected(case, evaluation):
    parts = collect(case, evaluation)
    return {
        'mora': parts['mora'], 'interesCompensatorio': D(parts['original']) + D(parts['extra']),
        'capital': parts['capital'], 'total': parts['total'],
    }, parts


def verify_overdue(qa, fixtures, cut_day):
    from playwright.sync_api import expect

    qa.request('POST', 'cutoffs/generate', data={'cycleDate': cut_day.isoformat()})
    for fixture in fixtures:
        case = fixture.case
        _, due = cycle(datetime.fromisoformat(case['purchase']), case['cutoffDay'], case['cutoffTime'],
                       case['paymentDay'])
        evaluation = due + timedelta(days=case['lateDays'])
        try:
            expected, parts = receivable_expected(case, evaluation)
            route = 'collections/client/' + fixture.customer
            pending = qa.request('GET', route, params={'paymentDate': evaluation.isoformat()})
            for field, amount in expected.items():
                decimal_equal('pending.' + field, pending['imputationBreakdown'][field], amount)
            decimal_equal('original', pending['originalCompensatoryInterest'], parts['original'])
            decimal_equal('additional', pending['overdueCompensatoryInterest'], parts['extra'])
            equal('late days', pending['overdueDays'], case['lateDays'])

            page = qa.collection_screen(fixture, evaluation)
            imputation = page.get_by_test_id('collections-imputation-card')
            expect(imputation.get_by_role('heading')).to_contain_text(money_label(expected['total'], fixture.currency))
            labels = ('1. Interés moratorio', '2. Interés compensatorio', '3. Capital')
            for label, field in zip(labels, ('mora', 'interesCompensatorio', 'capital'), strict=True):
                expect(imputation.get_by_text(label, exact=True).locator('..')).to_contain_text(
                    money_label(expected[field], fixture.currency))
            if D(parts['extra']) > 0:
                expect(page.get_by_test_id('collections-comp-breakdown')).to_contain_text(
                    money_label(parts['extra'], fixture.currency))
            short = qa.request('POST', 'payments', status=422,
                               data=dict(cutOffId=pending['cutOffId'], amountReceived=str(D(parts['total']) - D('.01')),
                                         paymentMethod='EFECTIVO', paymentDate=evaluation.isoformat()))
            equal('partial payment error', short['code'], 'PARTIAL_PAYMENT_REJECTED')
            equal('balance after rejection', qa.request('GET', route, params={'paymentDate': evaluation.isoformat()})
                  ['totalDueToday'], pending['totalDueToday'])
            with page.expect_response(lambda r: endpoint(r, 'POST', 'payments')) as response:
                page.get_by_test_id('collections-submit-btn').click()
            equal('payment HTTP', response.value.status, 201)
            receipt_allocation(decode(response.value), expected, fixture.ticket)
            expect(page.get_by_test_id('collections-receipt-card')).to_contain_text(
                money_label(expected['total'], fixture.currency))
        except Exception as error:
            raise AssertionError(f'seed={SEED} input={json.dumps(case)} evaluation={evaluation}: {error}') from error
    log('overdue', passed=len(fixtures), matching_receipts=len(fixtures), rejected_partial=len(fixtures))


def verify_early(qa, fixtures):
    from playwright.sync_api import expect

    for fixture in fixtures:
        case = fixture.case
        purchase = datetime.fromisoformat(case['purchase']).date()
        evaluation = purchase + timedelta(days=case['earlyDays'])
        try:
            parts = collect(case, evaluation)
            pending = qa.request('GET', 'collections/client/' + fixture.customer,
                                 params={'paymentDate': evaluation.isoformat()})
            option = next(x for x in pending['earlySettlementOptions'] if x['targetId'] == fixture.purchase_id)
            for field, expected in (('accruedInterest', parts['accrued']), ('scheduledInterest', parts['original']),
                                    ('savings', parts['savings']), ('totalToPayToday', parts['earlyTotal'])):
                decimal_equal(field, option[field], expected)
            equal('elapsed days', option['elapsedDays'], case['earlyDays'])
            page = qa.collection_screen(fixture, evaluation)
            card = page.get_by_test_id('collections-early-option-' + fixture.purchase_id)
            expect(card).to_contain_text(money_label(parts['earlyTotal'], fixture.currency))
            expect(card).to_contain_text(money_label(parts['savings'], fixture.currency))
            if case['earlyDays'] == 0:
                expect(card.get_by_test_id('collections-early-zero-days-badge')).to_contain_text(
                    money_label('0.00', fixture.currency))
            short = qa.request('POST', 'payments/early-settle', status=422, data=dict(
                targetType='COMPRA', targetId=fixture.purchase_id,
                amountReceived=str(D(parts['earlyTotal']) - D('.01')), paymentMethod='EFECTIVO',
                paymentDate=evaluation.isoformat(),
            ))
            equal('partial early payment error', short['code'], 'PARTIAL_PAYMENT_REJECTED')
            page.get_by_test_id('collections-early-settle-btn-' + fixture.purchase_id).click()
            with page.expect_response(lambda r: endpoint(r, 'POST', 'payments/early-settle')) as response:
                page.get_by_test_id('collections-early-confirm-btn').click()
            equal('early payment HTTP', response.value.status, 201)
            receipt_allocation(decode(response.value),
                               dict(mora='0.00', interesCompensatorio=parts['accrued'], capital=parts['capital'],
                                    total=parts['earlyTotal']), fixture.ticket)
            expect(page.get_by_test_id('collections-receipt-card')).to_contain_text(
                money_label(parts['earlyTotal'], fixture.currency))
        except Exception as error:
            raise AssertionError(f'seed={SEED} input={json.dumps(case)} evaluation={evaluation}: {error}') from error
    log('early', passed=len(fixtures), matching_receipts=len(fixtures), rejected_partial=len(fixtures))


def historical_cases(today):
    cutoff = date(today.year - 1, 9, 28)
    cases = list(scenarios(100))
    clients = {currency: Fixture({**cases[i], 'currency': currency, 'purchase': today.isoformat() + 'T00:00:00'},
                                  'SIM', i + 1) for i, currency in enumerate(('PEN', 'USD'))}
    late = []
    early = []
    for i, case in enumerate(cases[:30]):
        principal = str(max(D('5.00'), D(case['amount'])))
        purchase = datetime.combine(cutoff - timedelta(days=i % 24 + 1), datetime.min.time())
        late.append(Fixture(dict(case, purchase=purchase.isoformat(), cutoffDay=28, cutoffTime='23:59:00',
                                 amount=principal, lateDays=120 if i == 29 else case['lateDays']), 'LATE', i + 1))
        if i < 20:
            purchase = date(today.year - 1, 7, 29)
            days = 0 if i == 0 else 60 if i == 19 else case['earlyDays']
            early.append(Fixture(dict(case, amount=principal, purchase=purchase.isoformat() + 'T10:00:00',
                                      cutoffDay=28, cutoffTime='23:59:00', paymentDay=28, earlyDays=days),
                                 'EARLY', i + 1))
    return cutoff, clients, late, early


def run_with_browser(demo_key):
    from playwright.sync_api import sync_playwright

    with sync_playwright() as playwright, playwright.chromium.launch(channel='chrome') as browser:
        context = browser.new_context(locale='es-PE', timezone_id='America/Lima', service_workers='block')
        context.set_default_timeout(15000)
        try:
            qa = LocalQA(context, context.new_page(), demo_key)
            qa.reset()
            health = decode(context.request.get(ORIGIN + '/api/health'))
            equal('clock mode', health['fixedClock'], False)
            today = date.fromisoformat(health['operationalDate'])
            session = qa.sign_in()
            cutoff, clients, late, early = historical_cases(today)
            seed_history(clients.values(), session)
            verify_simulations(qa, clients)
            seed_history(late, session)
            verify_overdue(qa, late, cutoff)
            seed_history(early, session)
            verify_early(qa, early)
        finally:
            context.close()


def run_http():
    if subprocess.check_output((*COMPOSE, 'ps', '-aq'), cwd=ROOT).strip():
        raise RuntimeError('The isolated financial QA project already contains containers')
    demo_key = secrets.token_urlsafe(32)
    settings = os.environ.copy()
    settings.update(CREDI_CLOCK_FIXED_INSTANT='', CREDI_CLOCK_FIXED_DATE='', CREDI_DEMO_BASELINE='expo',
                    CREDI_DEMO_ENABLED='true', CREDI_DEMO_KEY=demo_key)
    try:
        subprocess.run((*COMPOSE, 'up', '-d', '--build', '--wait', 'postgres', 'backend', 'frontend'),
                       cwd=ROOT, env=settings, check=True)
        run_with_browser(demo_key)
    finally:
        subprocess.run((*COMPOSE, 'down', '--volumes'), cwd=ROOT, env=settings, check=True)
