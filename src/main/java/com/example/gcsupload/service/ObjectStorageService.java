package com.example.gcsupload.service;

import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import com.example.gcsupload.bean.UploadedFileResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public interface ObjectStorageService {
    void createBucketIfNotExists(String bucketName);

    // Return URL/key and any metadata you want in the response
    com.example.gcsupload.service.GcsUploadService.UploadedFileResponse upload(byte[] data, String bucket, String objectName, String contentType);
}