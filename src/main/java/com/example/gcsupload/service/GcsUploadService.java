package com.example.gcsupload.service;

import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GcsUploadService {

	
	private final Storage storage = StorageOptions.getDefaultInstance().getService();

	
    @Value("${gcs.bucket-name}")
    private String bucketName;

    @Value("${gcs.prefix:uploads/}")
    private String prefix;

    public UploadedFileResponse uploadPdf(byte[] bytes, String originalFilename) throws IOException {
        if (originalFilename == null || !originalFilename.toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Only .pdf files are allowed");
        }

        String objectName = prefix + UUID.randomUUID() + "-" + originalFilename.replace(" ", "_");

        BlobInfo blobInfo = BlobInfo.newBuilder(bucketName, objectName)
                .setContentType("application/pdf")
                .build();
        
        //create the storage bucket
        storage.create(blobInfo, bytes);
        
        return new UploadedFileResponse(bucketName, objectName, "gs://" + bucketName + "/" + objectName);
    }

    public record UploadedFileResponse(String bucket, String objectName, String gsUri) {}
    
}
