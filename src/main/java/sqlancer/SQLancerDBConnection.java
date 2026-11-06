/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

public interface SQLancerDBConnection
extends AutoCloseable {
    public String getDatabaseVersion() throws Exception;
}

