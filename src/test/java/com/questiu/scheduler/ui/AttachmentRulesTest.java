package com.questiu.scheduler.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AttachmentRulesTest {

    private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 1};
    private static final byte[] PDF = {'%', 'P', 'D', 'F', 1};

    @Test
    void acceptsTheThreeKindsWhateverTheCase() {
        assertEquals("image/jpeg", AttachmentRules.check("mc.JPG", JPG).mimeType());
        assertEquals("image/png", AttachmentRules.check("mc.png", PNG).mimeType());
        assertEquals("application/pdf", AttachmentRules.check("mc.pdf", PDF).mimeType());
    }

    @Test
    void refusesOtherNamesAndRenamedFiles() {
        assertThrows(IllegalArgumentException.class, () -> AttachmentRules.check("mc.exe", JPG));
        assertThrows(IllegalArgumentException.class, () -> AttachmentRules.check("mc.pdf", JPG));
        assertThrows(IllegalArgumentException.class, () -> AttachmentRules.check("mc.jpg", new byte[0]));
    }

    @Test
    void allowsExactlyTwoMegabytesButNotMore() {
        byte[] full = new byte[AttachmentRules.MAX_BYTES];
        System.arraycopy(PDF, 0, full, 0, PDF.length);
        assertNotNull(AttachmentRules.check("mc.pdf", full));
        byte[] over = java.util.Arrays.copyOf(full, AttachmentRules.MAX_BYTES + 1);
        assertThrows(IllegalArgumentException.class, () -> AttachmentRules.check("mc.pdf", over));
    }
}
