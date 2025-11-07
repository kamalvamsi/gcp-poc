package com.example.gcsupload;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class GcsUploadApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(GcsUploadApiApplication.class, args);
		System.out.println("GCS Upload API");
	}

}
