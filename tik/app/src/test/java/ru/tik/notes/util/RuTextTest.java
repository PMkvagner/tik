package ru.tik.notes.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RuTextTest {

    @Test
    public void choosesCorrectFormForRussianCounts() {
        assertEquals(1, RuText.pluralForm(1));
        assertEquals(1, RuText.pluralForm(31));
        assertEquals(2, RuText.pluralForm(2));
        assertEquals(2, RuText.pluralForm(104));
        assertEquals(3, RuText.pluralForm(0));
        assertEquals(3, RuText.pluralForm(11));
        assertEquals(3, RuText.pluralForm(12));
        assertEquals(3, RuText.pluralForm(14));
        assertEquals(3, RuText.pluralForm(25));
    }

    @Test
    public void formatsRussianWordForms() {
        assertEquals("10 пунктов", RuText.plural(10, "%d пункт", "%d пункта", "%d пунктов"));
        assertEquals("1 заметка", RuText.plural(1, "%d заметка", "%d заметки", "%d заметок"));
        assertEquals("3 заметки", RuText.plural(3, "%d заметка", "%d заметки", "%d заметок"));
    }
}
