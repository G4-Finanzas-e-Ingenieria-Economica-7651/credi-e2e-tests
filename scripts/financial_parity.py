import argparse
import calendar
from datetime import date, datetime, time, timedelta
from decimal import Decimal, ROUND_DOWN, ROUND_HALF_UP, getcontext
from itertools import product
import json
from pathlib import Path
from random import Random

getcontext().prec = 50

D = Decimal
SEED = 20261203
ROOT = Path(__file__).resolve().parents[2]
PERIODS = dict(DIARIA=1, QUINCENAL=15, MENSUAL=30, TRIMESTRAL=90, SEMESTRAL=180, ANUAL=360)
CAPS = (1, 15, 30, 90, 180, 360)
HORIZONS = (0, 1, 5, 9, 13, 25, 30, 66, 90, 180, 360)
CEILINGS = {
    'PEN': {'comp': D('1.1468'), 'mora': D('.1720')},
    'USD': {'comp': D('1.0314'), 'mora': D('.1547')},
}
TIMES = ('00:00:00', '08:30:00', '12:00:00', '18:15:30', '23:59:00')
MONTHS = ((2027, 2), (2028, 2), (2026, 11), (2026, 7), (2026, 12))
RATE_SHAPES = tuple(product(('EFECTIVA', 'NOMINAL'), PERIODS, CAPS))


def money(amount):
    return amount.quantize(D('.01'), rounding=ROUND_HALF_UP)


def percent(rate):
    return format((100 * rate).quantize(D('.0000001'), rounding=ROUND_HALF_UP), 'f')


def effective(rate, days):
    kind, period, cap, declared = rate
    declared = D(declared)
    period_days = PERIODS[period]
    if kind == 'EFECTIVA':
        return (1 + declared) ** (D(days) / period_days) - 1
    return (1 + declared * cap / period_days) ** (D(days) / cap) - 1


def quote(shape, tea):
    kind, period, cap = shape
    period_days = PERIODS[period]
    if kind == 'EFECTIVA':
        raw = (1 + tea) ** (D(period_days) / 360) - 1
    else:
        raw = ((1 + tea) ** (D(cap) / 360) - 1) * D(period_days) / cap
    return [kind, period, cap, str(raw.quantize(D('.0000000001'), rounding=ROUND_DOWN))]


def monthly(anchor, desired_day, shift):
    year, month = divmod(anchor.year * 12 + anchor.month - 1 + shift, 12)
    return date(year, month + 1, min(desired_day, calendar.monthrange(year, month + 1)[1]))


def cycle(purchase, cut_day, cut_time, pay_day):
    cutoff = datetime.combine(purchase.date().replace(day=cut_day), time.fromisoformat(cut_time))
    if purchase > cutoff:
        cutoff = datetime.combine(monthly(cutoff.date(), cut_day, 1), cutoff.time())
    return cutoff, monthly(cutoff.date(), pay_day, int(pay_day <= cut_day))


def interest(principal, rate, days):
    return money(principal * effective(rate, days))


def annual_cost(principal, rows, origin):
    flows = [(D(row[4]), (date.fromisoformat(row[0]) - origin).days) for row in rows if D(row[4]) > 0]
    if sum(amount for amount, _ in flows) <= principal:
        return D(0)
    def present_value(log_rate):
        return sum(amount * (-log_rate * days / 360).exp() for amount, days in flows)

    low, high = D(0), D(1)
    while present_value(high) > principal:
        high *= 2
    for _ in range(98):
        midpoint = (low + high) / 2
        if present_value(midpoint) > principal:
            low = midpoint
        else:
            high = midpoint
    return ((low + high) / 2).exp() - 1


def simulate(case):
    purchase = datetime.fromisoformat(case['purchase'])
    principal, rate = D(case['amount']), case['comp']
    cutoff, payment = cycle(purchase, case['cutoffDay'], case['cutoffTime'], case['paymentDay'])
    n = case['n']
    days = (payment - purchase.date()).days if case['grace'] else 0
    balance = capital = money(principal * (1 + effective(rate, days)))
    monthly_rate = effective(rate, 30)
    factor = sum((1 + monthly_rate) ** -k for k in range(1, n + 1))
    regular = money(capital / factor)
    rows = []
    if case['grace']:
        rows.append([payment.isoformat(), True, str(capital - principal), '0.00', '0.00', str(capital)])
    anchor = payment if case['grace'] else purchase.date()
    day = case['paymentDay'] if case['grace'] else anchor.day
    for k in range(1, n + 1):
        accrued = money(balance * monthly_rate)
        amortization = balance if k == n else min(balance, max(D('0.00'), regular - accrued))
        balance -= amortization
        rows.append([monthly(anchor, day, k).isoformat(), False, str(accrued), str(amortization),
                     str(amortization + accrued), str(balance)])
    cost = annual_cost(principal, rows, purchase.date())
    return dict(
        cutoff=cutoff.isoformat(), graceDays=days,
        firstPaymentDate=next(row[0] for row in rows if not row[1]),
        capitalizedPrincipal=str(capital), constantInstallment=str(regular),
        totalInterest=str(sum(D(row[2]) for row in rows)),
        totalPayable=str(sum(D(row[4]) for row in rows)),
        tea=percent(effective(rate, 360)), tem=percent(monthly_rate), tcea=percent(cost), rows=rows,
        tceaStored=str(cost.quantize(D('.0000000001'), rounding=ROUND_HALF_UP)),
    )


def collect(case, payment_date):
    purchase = datetime.fromisoformat(case['purchase'])
    _, due = cycle(purchase, case['cutoffDay'], case['cutoffTime'], case['paymentDay'])
    amount = D(case['amount'])
    original = interest(amount, case['comp'], (due - purchase.date()).days)
    accrued = interest(amount, case['comp'], (payment_date - purchase.date()).days)
    late_days = max(0, (payment_date - due).days)
    extra = accrued - original if late_days else D('0.00')
    mora = interest(amount + original, case['mora'], late_days)
    return dict(capital=str(amount), original=str(original), extra=str(extra), mora=str(mora),
                due=due.isoformat(), total=str(amount + original + extra + mora),
                accrued=str(accrued), savings=str(max(D('0.00'), original - accrued)),
                earlyTotal=str(amount + accrued))


def conversion_vectors():
    for currency, group in CEILINGS.items():
        for use, cap in group.items():
            levels = (D(0), D('.0001'), cap / 4, cap / 2, cap * 3 / 4, cap - D('.0001'), cap)
            for shape, level in product(RATE_SHAPES, levels):
                rate = quote(shape, level)
                results = [effective(rate, days) for days in HORIZONS]
                yield [currency, use, rate, [str(value) for value in results], [percent(v) for v in results]]


def calendar_configurations():
    random = Random(SEED)
    edges = [(1, '00:00:00', 1, (2026, 12)), (28, '18:15:30', 30, (2028, 2)),
             (28, '23:59:00', 30, (2027, 2)), (28, '00:00:00', 28, (2028, 2))]
    for i in range(300):
        yield edges[i] if i < len(edges) else (
            1 + i % 28, TIMES[i % len(TIMES)], 1 + i % 30, random.choice(MONTHS),
        )


def calendar_vectors():
    for cut_day, cut_time, pay_day, (year, month) in calendar_configurations():
        anchor = datetime.combine(date(year, month, cut_day), time.fromisoformat(cut_time))
        for seconds in (-1, 0, 1):
            purchase = anchor + timedelta(seconds=seconds)
            cutoff, payment = cycle(purchase, cut_day, cut_time, pay_day)
            yield [purchase.isoformat(), cut_day, cut_time, pay_day, cutoff.isoformat(), payment.isoformat()]


def scenarios(count):
    random = Random(SEED)
    calendar_rows = list(calendar_vectors())
    shapes = list(RATE_SHAPES)
    random.shuffle(shapes)
    for i in range(count):
        purchase, cut_day, cut_time, pay_day, _, _ = calendar_rows[i % len(calendar_rows)]
        currency = tuple(CEILINGS)[i % 2]
        ceiling = CEILINGS[currency]
        comp = quote(shapes[(i - 4) % len(shapes)], ceiling['comp'] * D(i % 11) / 10)
        mora = quote(shapes[(i * 5) % len(shapes)], ceiling['mora'] * D(i % 9) / 8)
        case = dict(
            id=i + 1, amount=str(D(random.randint(500, 2_000_000)) / 100), n=i % 12 + 1,
            currency=currency, purchase=purchase, cutoffDay=cut_day, cutoffTime=cut_time,
            paymentDay=pay_day, grace=(i // 12 + i) % 2 == 0, comp=comp, mora=mora,
            lateDays=(i * 17) % 121, earlyDays=(i * 11) % 61,
        )
        if i < 3:
            case.update(amount='500.00', purchase='2028-02-28T18:15:30', cutoffDay=28,
                        cutoffTime='18:15:30', paymentDay=30, grace=i == 2)
            case['comp'] = ['NOMINAL', 'ANUAL', 1, '.0019' if i == 1 else '.36']
        if i == 3:
            case.update(amount='0.01', n=12, comp=['EFECTIVA', 'ANUAL', 1, '0'], lateDays=120, earlyDays=60)
        if i == 4:
            case.update(amount='20000.00', lateDays=0, earlyDays=0)
        if i == 5:
            case['amount'] = '5.00'
        if 6 <= i <= 9:
            period, fraction = (('MENSUAL', '.005'), ('ANUAL', '.0616778118'), ('ANUAL', '.0616778119'),
                                ('ANUAL', '.06167781186449828'))[i - 6]
            case.update(amount='501.00', n=3, grace=False, purchase='2026-10-20T10:00:00',
                        cutoffDay=25, cutoffTime='20:00:00', paymentDay=5,
                        comp=['EFECTIVA', period, 1, fraction])
        yield case


def expected_case(case):
    purchase = datetime.fromisoformat(case['purchase'])
    _, due = cycle(purchase, case['cutoffDay'], case['cutoffTime'], case['paymentDay'])
    early = min(due, purchase.date() + timedelta(days=case['earlyDays']))
    return {
        **case, 'expected': simulate(case),
        'late': collect(case, due + timedelta(days=case['lateDays'])),
        'early': collect(case, early),
    }


def write_vectors():
    backend = ROOT / 'backend/src/test/resources/financial-math-vectors.json'
    frontend = ROOT / 'frontend/src/app/core/offline/financial-math-vectors.json'
    cases = [expected_case(case) for case in scenarios(500)]
    rates = list(conversion_vectors())
    calendar_rows = list(calendar_vectors())
    offline_cases = []
    for case in cases[:300]:
        purchase = datetime.fromisoformat(case['purchase'])
        due = date.fromisoformat(case['late']['due'])
        billed = case['late']['original']
        offline_cases.append({
            **{k: v for k, v in case.items() if k not in ('late', 'early')},
            'single': dict(paymentDate=due.isoformat(), elapsedDays=(due - purchase.date()).days,
                           interest=billed, total=str(D(case['amount']) + D(billed))),
        })
    for path, content in (
        (backend, dict(seed=SEED, horizons=HORIZONS, rates=rates, calendar=calendar_rows, cases=cases)),
        (frontend, dict(seed=SEED, horizons=HORIZONS,
                        rates=[[*r[:3], [format(D(v), '.18g') for v in r[3]], r[4]] for r in rates],
                        cases=offline_cases)),
    ):
        path.parent.mkdir(parents=True, exist_ok=True)
        with path.open('w', encoding='utf-8', newline='\n') as output:
            output.write('{\n')
            for i, (key, value) in enumerate(content.items()):
                if isinstance(value, list):
                    output.write(f'  "{key}": [\n')
                    output.write(',\n'.join('    ' + json.dumps(item, separators=(',', ':')) for item in value))
                    output.write('\n  ]')
                else:
                    output.write(f'  "{key}": {json.dumps(value)}')
                output.write(',\n' if i + 1 < len(content) else '\n')
            output.write('}\n')
    print(json.dumps(dict(seed=SEED, rates=len(rates) * len(HORIZONS), calendar=len(calendar_rows),
                          backend=len(cases), frontend=300)))


def main():
    parser = argparse.ArgumentParser(description='Credi parity against Python Decimal(50), seed 20261203.')
    parser.add_argument('command', choices=('vectors', 'http'), help=(
        'vectors regenerates the native fixtures. http compares the production motors and collections UI '
        'in isolated Docker Compose and requires Playwright with Chrome, Node and the frontend npm dependencies.'
    ))
    args = parser.parse_args()
    if args.command == 'vectors':
        write_vectors()
    else:
        from financial_api import run_http

        run_http()


if __name__ == '__main__':
    main()
