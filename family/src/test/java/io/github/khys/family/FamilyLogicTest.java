package io.github.khys.family;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FamilyLogicTest {
    @Test
    public void normalizeEmailTrimsAndLowers() {
        assertEquals("a@example.com",
                FamilyLogic.normalizeEmail("  A@Example.COM "));
        assertEquals("", FamilyLogic.normalizeEmail(null));
    }

    @Test
    public void looksLikeEmailChecksShape() {
        assertTrue(FamilyLogic.looksLikeEmail("wife@example.co.jp"));
        assertFalse(FamilyLogic.looksLikeEmail("wife.example.com"));
        assertFalse(FamilyLogic.looksLikeEmail("a b@example.com"));
        assertFalse(FamilyLogic.looksLikeEmail("a@b@example.com"));
        assertFalse(FamilyLogic.looksLikeEmail(null));
    }

    @Test
    public void friendlyErrorMapsKnownCodes() {
        assertEquals("権限がありません",
                FamilyLogic.friendlyErrorMessage("PERMISSION_DENIED x"));
        assertEquals("通信できませんでした",
                FamilyLogic.friendlyErrorMessage("UNAVAILABLE"));
    }
}
