package io.github.khys.family;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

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
    public void autoCreateWhenLoggedInWithoutFamilyOrInvite() {
        assertEquals(FamilyLogic.AutoCreateDecision.CREATE,
                FamilyLogic.decideAutoCreate(true, false, 0));
    }

    @Test
    public void autoCreateWaitsWhileInvitePending() {
        assertEquals(FamilyLogic.AutoCreateDecision.WAIT_FOR_INVITE,
                FamilyLogic.decideAutoCreate(true, false, 1));
        // 辞退して招待が消えたら作成する。
        assertEquals(FamilyLogic.AutoCreateDecision.CREATE,
                FamilyLogic.decideAutoCreate(true, false, 0));
    }

    @Test
    public void autoCreateSkipsWhenAlreadyMember() {
        assertEquals(FamilyLogic.AutoCreateDecision.ALREADY_MEMBER,
                FamilyLogic.decideAutoCreate(true, true, 0));
        assertEquals(FamilyLogic.AutoCreateDecision.ALREADY_MEMBER,
                FamilyLogic.decideAutoCreate(true, true, 1));
    }

    @Test
    public void selfInviteDoesNotBlockAutoCreate() {
        // 自分宛て自分発の招待は承認待ちに数えず、自動作成へ進む
        // （同一アカウントの別端末で承認を求めない）。
        assertTrue(FamilyLogic.isSelfInvite("uid-me", "uid-me"));
        assertFalse(FamilyLogic.isSelfInvite("uid-other", "uid-me"));
        assertFalse(FamilyLogic.isSelfInvite("", "uid-me"));
        assertFalse(FamilyLogic.isSelfInvite("uid-me", ""));
        assertEquals(0, FamilyLogic.countInvitesFromOthers(
                Arrays.asList("uid-me"), "uid-me"));
        assertEquals(FamilyLogic.AutoCreateDecision.CREATE,
                FamilyLogic.decideAutoCreate(true, false,
                        Arrays.asList("uid-me"), "uid-me"));
    }

    @Test
    public void inviteFromOtherStillWaits() {
        // 他者からの招待は従来どおり承認/辞退を待つ。
        assertEquals(1, FamilyLogic.countInvitesFromOthers(
                Arrays.asList("uid-me", "uid-other"), "uid-me"));
        assertEquals(FamilyLogic.AutoCreateDecision.WAIT_FOR_INVITE,
                FamilyLogic.decideAutoCreate(true, false,
                        Arrays.asList("uid-me", "uid-other"), "uid-me"));
        assertEquals(FamilyLogic.AutoCreateDecision.WAIT_FOR_INVITE,
                FamilyLogic.decideAutoCreate(true, false,
                        Arrays.asList("uid-other"), "uid-me"));
    }

    @Test
    public void memberWithInviteStillSyncs() {
        // 所属済みなら招待があっても同期は止めない。
        assertEquals(FamilyLogic.AutoCreateDecision.ALREADY_MEMBER,
                FamilyLogic.decideAutoCreate(true, true,
                        Arrays.asList("uid-other"), "uid-me"));
        assertEquals(FamilyLogic.AutoCreateDecision.ALREADY_MEMBER,
                FamilyLogic.decideAutoCreate(true, true,
                        Arrays.asList("uid-me"), "uid-me"));
    }

    @Test
    public void autoCreateSkipsWhenLoggedOut() {
        assertEquals(FamilyLogic.AutoCreateDecision.NOT_LOGGED_IN,
                FamilyLogic.decideAutoCreate(false, false, 0));
    }

    @Test
    public void soloFamilyIdIsDeterministicPerUid() {
        assertEquals(FamilyLogic.soloFamilyId("uid-a"),
                FamilyLogic.soloFamilyId("uid-a"));
        assertFalse(FamilyLogic.soloFamilyId("uid-a")
                .equals(FamilyLogic.soloFamilyId("uid-b")));
        assertTrue(FamilyLogic.soloFamilyId("uid-a").startsWith("solo-"));
        assertFalse(FamilyLogic.soloFamilyId("uid-a").contains("uid-a"));
    }

    @Test
    public void preferredFamilyPrefersTwoMembers() {
        assertEquals(1, FamilyLogic.preferredFamilyIndex(
                Arrays.asList(1, 2)));
        assertEquals(0, FamilyLogic.preferredFamilyIndex(
                Arrays.asList(2, 1)));
        assertEquals(0, FamilyLogic.preferredFamilyIndex(
                Collections.singletonList(1)));
        assertEquals(-1, FamilyLogic.preferredFamilyIndex(
                Collections.emptyList()));
    }

    @Test
    public void friendlyErrorMapsKnownCodes() {
        assertEquals("権限がありません",
                FamilyLogic.friendlyErrorMessage("PERMISSION_DENIED x"));
        assertEquals("通信できませんでした",
                FamilyLogic.friendlyErrorMessage("UNAVAILABLE"));
    }
}
