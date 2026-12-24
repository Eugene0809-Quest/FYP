package com.questiu.scheduler.model;

/** A file a staff member attached to a leave request (leave_attachment, migration 014). */
public record LeaveAttachment(String fileName, String mimeType, byte[] content) {
}
