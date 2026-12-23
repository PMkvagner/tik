package ru.tik.notes.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import ru.tik.notes.data.TikItem;

public class TikRulesTest {

    private static TikItem item(String text, boolean done) {
        return new TikItem(0L, 0L, text, done, 0);
    }

    @Test
    public void cleanItemsTrimsDropsBlankRowsAndRenumbersPositions() {
        List<TikItem> cleaned = TikRules.cleanItems(Arrays.asList(
                item("  Первый пункт  ", false),
                item("   ", true),
                null,
                item("", false),
                item("Второй\tпункт", true)
        ));
        assertEquals(2, cleaned.size());
        assertEquals("Первый пункт", cleaned.get(0).getText());
        assertEquals(0, cleaned.get(0).getPosition());
        assertFalse(cleaned.get(0).isDone());
        assertEquals("Второй\tпункт", cleaned.get(1).getText());
        assertEquals(1, cleaned.get(1).getPosition());
        assertTrue(cleaned.get(1).isDone());
    }

    @Test
    public void cleanItemsHandlesNullAndEmptyLists() {
        assertTrue(TikRules.cleanItems(null).isEmpty());
        assertTrue(TikRules.cleanItems(Collections.emptyList()).isEmpty());
    }

    @Test
    public void blankNoteNeedsNoTitleAndNoNonBlankItems() {
        assertTrue(TikRules.isBlank("   ", Arrays.asList(item("", true), item(" \n", false))));
        assertTrue(TikRules.isBlank(null, null));
        assertFalse(TikRules.isBlank("Купить билеты", Collections.emptyList()));
        assertFalse(TikRules.isBlank(" ", Collections.singletonList(item("Позвонить", false))));
    }

    @Test
    public void displayTitleCollapsesWhitespaceAndHasPlaceholder() {
        assertEquals("Рабочий план", TikRules.displayTitle("  Рабочий \n план  "));
        assertEquals(TikRules.UNTITLED, TikRules.displayTitle("  \n "));
    }

    @Test
    public void unknownColourFallsBackToYellow() {
        assertEquals(TikRules.COLOR_CORAL, TikRules.normalizeColor("coral"));
        assertEquals(TikRules.COLOR_YELLOW, TikRules.normalizeColor("red"));
        assertEquals(TikRules.COLOR_YELLOW, TikRules.normalizeColor(null));
    }

    @Test
    public void percentIsRoundedAndSafe() {
        assertEquals(0, TikRules.percent(0, 0));
        assertEquals(0, TikRules.percent(3, 0));
        assertEquals(33, TikRules.percent(1, 3));
        assertEquals(67, TikRules.percent(2, 3));
        assertEquals(100, TikRules.percent(4, 4));
        assertEquals(100, TikRules.percent(9, 4));
        assertEquals(0, TikRules.percent(-2, 4));
    }

    @Test
    public void doneCountCountsOnlyCompletedRows() {
        assertEquals(2, TikRules.doneCount(Arrays.asList(
                item("a", true), item("b", false), item("c", true))));
        assertEquals(0, TikRules.doneCount(null));
    }
}
