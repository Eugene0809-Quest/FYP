package com.questiu.scheduler.ui;

import com.questiu.scheduler.model.LeaveAttachment;

import java.util.Locale;

/**
 * Which files may be attached to a sick leave request: JPG, PNG or PDF, up to
 * 2 MB. The first bytes are checked too, so a renamed file of another kind is
 * refused. This is a format check only, not a virus scan.
 */
public final class AttachmentRules {

    public static final int MAX_BYTES = 2 * 1024 * 1024;

    private AttachmentRules() {}

    /** The attachment to save, or IllegalArgumentException with a message for the user. */
    public static LeaveAttachment check(String fileName, byte[] content) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        String mime;
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) mime = "image/jpeg";
        else if (lower.endsWith(".png")) mime = "image/png";
        else if (lower.endsWith(".pdf")) mime = "application/pdf";
        else throw new IllegalArgumentException("Only JPG, PNG or PDF files can be attached.");
        if (content.length == 0) throw new IllegalArgumentException("That file is empty.");
        if (content.length > MAX_BYTES) throw new IllegalArgumentException("That file is larger than 2 MB.");
        boolean matches = switch (mime) {
            case "image/jpeg" -> startsWith(content, 0xFF, 0xD8, 0xFF);
            case "image/png" -> startsWith(content, 0x89, 'P', 'N', 'G');
            default -> startsWith(content, '%', 'P', 'D', 'F');
        };
        if (!matches) throw new IllegalArgumentException("The file's contents do not match its name.");
        String name = fileName.length() > 100 ? fileName.substring(fileName.length() - 100) : fileName;
        return new LeaveAttachment(name, mime, content);
    }

    private static boolean startsWith(byte[] content, int... start) {
        if (content.length < start.length) return false;
        for (int i = 0; i < start.length; i++) {
            if ((content[i] & 0xFF) != start[i]) return false;
        }
        return true;
    }
}
