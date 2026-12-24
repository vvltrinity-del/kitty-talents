package com.kittytalents.loader.neoforge.attachment;

import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;

public final class AttachmentHolder {
    private AttachmentHolder() {}

    /** Where an entity's NBT keeps its attachments. */
    public static final String ATTACHMENTS_NBT_KEY = AttachmentTarget.NBT_ATTACHMENT_KEY;
}
