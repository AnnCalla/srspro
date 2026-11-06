/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

public class IgnoreMeException
extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public IgnoreMeException() {
    }

    public IgnoreMeException(String message) {
        super(message);
    }

    public IgnoreMeException(String message, Throwable cause) {
        super(message, cause);
    }
}

