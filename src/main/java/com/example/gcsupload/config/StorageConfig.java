package com.example.gcsupload.config;

import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;

import java.io.FileInputStream;
import java.io.IOException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@SpringBootApplication
public class StorageConfig {

	 @Value("${gcs.credentials.file}")
	    private String credentialsFile;

	    @Value("${gcs.project-id}")
	    private String projectId;

	    @Bean
	    public Storage storage(@Value("${gcs.project-id}") String projectId,
	                           @Value("${gcs.credentials.file}") String credentialsFile) throws IOException {
	    	
	        return StorageOptions.newBuilder()
	                .setProjectId(projectId)
	                .setCredentials(
	                        ServiceAccountCredentials.fromStream(new FileInputStream(credentialsFile))
	                )
	                .build()
	                .getService();
	        

	    }
}