package com.credi.e2e.pages;

import java.text.Normalizer;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Base Page Object providing explicit {@link WebDriverWait} helpers and {@code data-testid} locators.
 */
public abstract class BasePage {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    /**
     * Initializes a Page Object bound to an active {@link WebDriver}.
     *
     * @param driver active Selenium WebDriver instance
     */
    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        this.wait.ignoring(StaleElementReferenceException.class);
    }

    /**
     * Builds a CSS selector targeting an exact {@code data-testid} attribute.
     *
     * @param testId exact {@code data-testid} attribute value
     * @return Selenium {@link By} locator
     */
    public static By byTestId(String testId) {
        return By.cssSelector("[data-testid='" + testId + "']");
    }

    protected WebElement waitForVisible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected WebElement waitForClickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    protected void click(By locator) {
        WebElement el = waitForClickable(locator);
        try {
            el.click();
        } catch (Exception ex) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", el);
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
        }
    }

    protected void clickTestId(String testId) {
        click(byTestId(testId));
    }

    protected void type(By locator, String text) {
        WebElement el = waitForVisible(locator);
        el.clear();
        String existing = el.getAttribute("value");
        if (existing != null && !existing.isEmpty()) {
            el.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
        }
        if (text != null && !text.isEmpty()) {
            el.sendKeys(text);
        }
    }

    protected void typeTestId(String testId, String text) {
        type(byTestId(testId), text);
    }

    protected void setInputValueWithEvents(String testId, String value) {
        WebElement el = waitForVisible(byTestId(testId));
        ((JavascriptExecutor) driver).executeScript(
                "const el = arguments[0];"
                        + "const desc = Object.getOwnPropertyDescriptor("
                        + "window.HTMLInputElement.prototype, 'value');"
                        + "desc.set.call(el, arguments[1]);"
                        + "el.dispatchEvent(new Event('input', { bubbles: true }));"
                        + "el.dispatchEvent(new Event('change', { bubbles: true }));",
                el, value);
    }

    protected void selectByValue(By locator, String value) {
        WebElement el = waitForVisible(locator);
        new Select(el).selectByValue(value);
    }

    protected void selectTestIdByValue(String testId, String value) {
        selectByValue(byTestId(testId), value);
    }

    protected void selectTestIdByVisibleText(String testId, String exactText) {
        WebElement el = waitForVisible(byTestId(testId));
        Select select = new Select(el);
        for (WebElement opt : select.getOptions()) {
            if (opt.getText().trim().equals(exactText)) {
                select.selectByVisibleText(opt.getText());
                return;
            }
        }
        throw new IllegalArgumentException("Option not found with text: " + exactText);
    }

    protected void selectTestIdByVisibleTextContaining(String testId, String fragment) {
        wait.until(d -> {
            WebElement el = d.findElement(byTestId(testId));
            return new Select(el).getOptions().stream()
                    .anyMatch(opt -> opt.getText().contains(fragment));
        });
        WebElement el = waitForVisible(byTestId(testId));
        Select select = new Select(el);
        for (WebElement opt : select.getOptions()) {
            if (opt.getText().contains(fragment)) {
                select.selectByVisibleText(opt.getText());
                return;
            }
        }
        throw new IllegalArgumentException("Option not found containing: " + fragment);
    }

    protected List<String> getSelectOptionTexts(String testId) {
        WebElement el = waitForVisible(byTestId(testId));
        return new Select(el).getOptions().stream()
                .map(opt -> opt.getText().trim())
                .toList();
    }

    protected void setCheckbox(String testId, boolean checked) {
        WebElement el = waitForClickable(byTestId(testId));
        if (el.isSelected() != checked) {
            click(byTestId(testId));
        }
    }

    protected String getText(By locator) {
        return wait.until(d -> {
            WebElement el = d.findElement(locator);
            return el.isDisplayed() ? el.getText().trim() : null;
        });
    }

    protected String getTextTestId(String testId) {
        return getText(byTestId(testId));
    }

    protected String getAttributeTestId(String testId, String attributeName) {
        return waitForVisible(byTestId(testId)).getAttribute(attributeName);
    }

    protected boolean isVisible(By locator) {
        try {
            List<WebElement> elements = driver.findElements(locator);
            return !elements.isEmpty() && elements.get(0).isDisplayed();
        } catch (StaleElementReferenceException ex) {
            List<WebElement> elements = driver.findElements(locator);
            return !elements.isEmpty() && elements.get(0).isDisplayed();
        }
    }

    protected boolean isTestIdVisible(String testId) {
        return isVisible(byTestId(testId));
    }

    protected boolean isTestIdEnabled(String testId) {
        return waitForVisible(byTestId(testId)).isEnabled();
    }

    protected void waitForUrlContains(String fragment) {
        wait.until(ExpectedConditions.urlContains(fragment));
    }

    protected void waitForInvisible(By locator) {
        wait.until(ExpectedConditions.invisibilityOfElementLocated(locator));
    }

    protected void scrollElementIntoView(WebElement element) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block:'center', inline:'nearest'});", element);
    }

    protected void scrollToTestId(String testId) {
        WebElement el = wait.until(ExpectedConditions.presenceOfElementLocated(byTestId(testId)));
        scrollElementIntoView(el);
    }

    protected void typeNumberAndBlur(String testId, String text) {
        WebElement el = waitForVisible(byTestId(testId));
        scrollElementIntoView(el);
        el.click();
        el.sendKeys(Keys.chord(Keys.CONTROL, "a"), text, Keys.TAB);
    }

    protected boolean isDialogOpen(String testId) {
        List<WebElement> dialogs = driver.findElements(byTestId(testId));
        if (dialogs.isEmpty()) {
            return false;
        }
        WebElement dialog = dialogs.get(0);
        return dialog.isDisplayed() && dialog.getAttribute("open") != null;
    }

    protected void waitForDialogOpen(String testId) {
        wait.until(d -> isDialogOpen(testId));
    }

    protected void waitForDialogClosed(String testId) {
        wait.until(d -> !isDialogOpen(testId));
    }

    /**
     * Returns the {@code data-testid} attribute of {@code document.activeElement}, or an empty string if absent.
     *
     * @return active element {@code data-testid} value
     */
    public String getActiveElementTestId() {
        Object res = ((JavascriptExecutor) driver).executeScript(
                "return document.activeElement ? (document.activeElement.getAttribute('data-testid') || '') : '';");
        return res == null ? "" : res.toString();
    }

    /**
     * Returns the uppercase tag name of {@code document.activeElement}.
     *
     * @return active element tag name (e.g. {@code INPUT}, {@code BUTTON})
     */
    public String getActiveElementTagName() {
        Object res = ((JavascriptExecutor) driver).executeScript(
                "return document.activeElement ? document.activeElement.tagName : '';");
        return res == null ? "" : res.toString();
    }

    /**
     * Normalizes accents and folds string case to lowercase for diacritic-insensitive assertions.
     *
     * @param raw input string
     * @return accent-stripped lowercase string
     */
    public static String normalizeAccentsLower(String raw) {
        if (raw == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD);
        return COMBINING_MARKS.matcher(decomposed).replaceAll("").toLowerCase(Locale.ROOT).trim();
    }

    /**
     * Audits the active page DOM for icon migration completeness, zero horizontal overflow,
     * and zero bounding-box overlap between icons/prefixes and form inputs or labels.
     *
     * @return structured {@link VisualGeometryReport} with measured DOM metrics
     */
    @SuppressWarnings("unchecked")
    public VisualGeometryReport inspectVisualGeometry() {
        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const lucideCount = document.querySelectorAll('lucide-icon').length;"
                + "const isShown = (el) => {"
                + "  if (!el) return false;"
                + "  const cs = getComputedStyle(el);"
                + "  if (cs.display === 'none' || cs.visibility === 'hidden' || Number(cs.opacity) === 0) return false;"
                + "  if (el.closest('dialog:not([open])')) return false;"
                + "  const r = el.getBoundingClientRect();"
                + "  return r.width > 2 && r.height > 2;"
                + "};"
                + "const outlineSvgs = Array.from(document.querySelectorAll('app-outline-icon svg')).filter(isShown);"
                + "const emptyOutlineSvgs = outlineSvgs.filter(s => s.querySelectorAll('path').length === 0).length;"
                + "const scrollWidth = document.documentElement.scrollWidth;"
                + "const innerWidth = window.innerWidth;"
                + "const overlaps = [];"
                + "const intersect2d = (a, b) => {"
                + "  const ox = Math.max(0, Math.min(a.right, b.right) - Math.max(a.left, b.left));"
                + "  const oy = Math.max(0, Math.min(a.bottom, b.bottom) - Math.max(a.top, b.top));"
                + "  return ox > 0.5 && oy > 0.5 ? ox : 0;"
                + "};"
                + "for (const group of document.querySelectorAll('.credi-input-group')) {"
                + "  if (!isShown(group)) continue;"
                + "  const ctrls = Array.from(group.querySelectorAll('input, select, textarea')).filter(isShown);"
                + "  const decs = Array.from(group.querySelectorAll("
                + "    '.credi-input-group-addon, .credi-input-prefix, .credi-input-group-btn, svg')).filter(isShown);"
                + "  for (const ctrl of ctrls) {"
                + "    const cr = ctrl.getBoundingClientRect();"
                + "    for (const dec of decs) {"
                + "      if (ctrl.contains(dec) || dec.contains(ctrl)) continue;"
                + "      const ox = intersect2d(dec.getBoundingClientRect(), cr);"
                + "      if (ox > 0) {"
                + "        overlaps.push('group:' + (ctrl.dataset.testid || ctrl.tagName) + ':' + ox.toFixed(1));"
                + "      }"
                + "    }"
                + "  }"
                + "}"
                + "const inFixedChrome = (el) => Boolean("
                + "  el.closest('nav[aria-label=\"Navegacion inferior movil\"], header.sticky, aside'));"
                + "const iconsOrPrefixes = Array.from(document.querySelectorAll("
                + "  '.credi-input-prefix, .credi-input-group-addon, app-outline-icon svg')).filter(isShown);"
                + "const formControls = Array.from(document.querySelectorAll('input, select, textarea')).filter(el => {"
                + "  if (!isShown(el)) return false;"
                + "  return !el.classList.contains('sr-only') && !el.classList.contains('visually-hidden');"
                + "});"
                + "const labels = Array.from(document.querySelectorAll('label')).filter(isShown);"
                + "for (const icon of iconsOrPrefixes) {"
                + "  const ir = icon.getBoundingClientRect();"
                + "  const iconFixed = inFixedChrome(icon);"
                + "  for (const ctrl of formControls) {"
                + "    if (ctrl.contains(icon) || icon.contains(ctrl)) continue;"
                + "    if (iconFixed !== inFixedChrome(ctrl)) continue;"
                + "    const ox = intersect2d(ir, ctrl.getBoundingClientRect());"
                + "    if (ox > 0) {"
                + "      overlaps.push('ctrl:' + (ctrl.dataset.testid || ctrl.tagName) + ':' + ox.toFixed(1));"
                + "    }"
                + "  }"
                + "  for (const lbl of labels) {"
                + "    if (lbl.contains(icon) || icon.contains(lbl)) continue;"
                + "    if (iconFixed !== inFixedChrome(lbl)) continue;"
                + "    const ox = intersect2d(ir, lbl.getBoundingClientRect());"
                + "    if (ox > 0) {"
                + "      overlaps.push('icon-lbl:' + (lbl.getAttribute('for') || 'lbl') + ':' + ox.toFixed(1));"
                + "    }"
                + "  }"
                + "}"
                + "for (const lbl of labels) {"
                + "  const lr = lbl.getBoundingClientRect();"
                + "  const lblFixed = inFixedChrome(lbl);"
                + "  for (const ctrl of formControls) {"
                + "    if (lbl.contains(ctrl) || ctrl.contains(lbl)) continue;"
                + "    if (lblFixed !== inFixedChrome(ctrl)) continue;"
                + "    const ox = intersect2d(lr, ctrl.getBoundingClientRect());"
                + "    if (ox > 0) {"
                + "      overlaps.push('lbl-ctrl:' + (lbl.getAttribute('for') || 'lbl') + ':' + ox.toFixed(1));"
                + "    }"
                + "  }"
                + "}"
                + "return {"
                + "  lucideCount: lucideCount,"
                + "  visibleOutlineSvgCount: outlineSvgs.length,"
                + "  emptyOutlineSvgCount: emptyOutlineSvgs,"
                + "  scrollWidth: scrollWidth,"
                + "  innerWidth: innerWidth,"
                + "  overlaps: overlaps"
                + "};");

        Map<String, Object> map = (Map<String, Object>) raw;
        int lucideCount = ((Number) map.get("lucideCount")).intValue();
        int visibleOutlineSvgCount = ((Number) map.get("visibleOutlineSvgCount")).intValue();
        int emptyOutlineSvgCount = ((Number) map.get("emptyOutlineSvgCount")).intValue();
        int scrollWidth = ((Number) map.get("scrollWidth")).intValue();
        int innerWidth = ((Number) map.get("innerWidth")).intValue();
        List<String> overlaps = (List<String>) map.get("overlaps");
        return new VisualGeometryReport(
                lucideCount,
                visibleOutlineSvgCount,
                emptyOutlineSvgCount,
                scrollWidth,
                innerWidth,
                List.copyOf(overlaps));
    }

    /**
     * Immutable geometry and icon integrity snapshot returned by {@link #inspectVisualGeometry()}.
     *
     * @param lucideCount count of legacy {@code <lucide-icon>} tags present in the DOM
     * @param visibleOutlineSvgCount count of visible rendered {@code <app-outline-icon>} SVGs
     * @param emptyOutlineSvgCount count of visible outline SVGs missing vector paths
     * @param scrollWidth document root scroll width in pixels
     * @param innerWidth viewport inner width in pixels
     * @param overlaps detected horizontal/2D overlap diagnostics
     */
    public record VisualGeometryReport(
            int lucideCount,
            int visibleOutlineSvgCount,
            int emptyOutlineSvgCount,
            int scrollWidth,
            int innerWidth,
            List<String> overlaps) {
    }
}
