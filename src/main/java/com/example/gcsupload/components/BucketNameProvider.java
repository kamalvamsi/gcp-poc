package com.example.gcsupload.components;

import org.springframework.stereotype.Component;

import com.example.gcsupload.service.ObjectStorageService;

@Component
public class BucketNameProvider {

    private final ObjectStorageService storage;
    private volatile String cachedBucketName; // simple in-memory cache

    public BucketNameProvider(ObjectStorageService storage) {
        this.storage = storage;
    }

    /** Returns an existing bucket that starts with 367 if already created in this process,
     *  otherwise generates 367 + 7-digit random and returns it.
     */
    public synchronized String getOrCreateBucket() {
        if (cachedBucketName != null) return cachedBucketName;

        String candidate = "369" + String.format("%05d", new java.util.Random().nextInt(10_000_000));
        // If your storage requires global uniqueness, you may want to loop until available.
        // storage.createBucketIfNotExists is idempotent; if it exists, it won't fail.
        storage.createBucketIfNotExists(candidate);
        this.cachedBucketName = candidate;
        return cachedBucketName;
    }
}