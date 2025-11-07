package com.example.gcsupload.controller;

import com.example.gcsupload.components.BucketNameProvider;
import com.example.gcsupload.service.FormExtractionService;
import com.example.gcsupload.service.GcsUploadService;
import com.example.gcsupload.service.GcsUploadService.UploadedFileResponse;
import com.example.gcsupload.service.ObjectStorageService;

import lombok.RequiredArgsConstructor;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.threeten.bp.format.DateTimeFormatter;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
public class UploadController {
	
    @Autowired
    private   GcsUploadService uploadService;
    
    @Autowired
    private  FormExtractionService extractionService;
    
    @Autowired
    private  ObjectStorageService storage;
    
    @Autowired
    private BucketNameProvider bucketNameProvider;

  
    
   
	/*
	 * public UploadController(ObjectStorageService storage, BucketNameProvider
	 * bucketNameProvider) { this.storage = storage; this.bucketNameProvider =
	 * bucketNameProvider; }
	 */

    @PostMapping(
            path = "/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<?> uploadFile(@RequestPart("file") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(new ErrorResponse("File is empty"));
            }

            if (!file.getOriginalFilename().toLowerCase().endsWith(".pdf")) {
                return ResponseEntity.badRequest().body(new ErrorResponse("Only PDF files are allowed"));
            }

            UploadedFileResponse resp = uploadService.uploadPdf(file.getBytes(), file.getOriginalFilename());
            return ResponseEntity.status(HttpStatus.CREATED).body(resp);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Upload failed: " + e.getMessage()));
        }
    }
    
    
    
    @PostMapping("/gcp/upload-files")
    public ResponseEntity<?> uploadFiles(@RequestPart("files") MultipartFile[] files) {
        try {

            if (files == null || files.length == 0) {
                return ResponseEntity.badRequest()
                        .body(new ErrorResponse("No files received"));
            }

            List<UploadedFileResponse> responses = new ArrayList<>();

            for (MultipartFile file : files) {

                if (file.isEmpty()) {
                    return ResponseEntity.badRequest()
                            .body(new ErrorResponse("One of the files is empty"));
                }

                if (!file.getOriginalFilename().toLowerCase().endsWith(".pdf")) {
                    return ResponseEntity.badRequest()
                            .body(new ErrorResponse("Only PDF files are allowed"));
                }

                UploadedFileResponse resp =
                        uploadService.uploadPdf(file.getBytes(), file.getOriginalFilename());

                responses.add(resp);
                System.out.println("Uploaded.."+file.getOriginalFilename());
            }
            

            return ResponseEntity.status(HttpStatus.CREATED).body(responses);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Upload failed: " + e.getMessage()));
        }
    }

    
    @PostMapping(path = "/quotes/{quoteId}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadQuoteArtifacts(
            @PathVariable String quoteId,

            // multiple PDFs
            @RequestPart(value = "brokerPdfs", required = false) MultipartFile[] brokerPdfs,

            // multiple Excel files
            @RequestPart(value = "censusExcel", required = false) MultipartFile[] censusExcel,

            // JSON text parts (can also be uploaded as files; here we accept text)
            @RequestPart(value = "ratesJson", required = false) String ratesJson,
            @RequestPart(value = "manualCensusJson", required = false) String manualCensusJson
    ) {
        try {
            if (isBlank(quoteId)) {
                return ResponseEntity.badRequest().body(new ErrorResponse("quoteId is required"));
            }

            // ensure bucket exists and matches 367 + 7-digit rule
            String bucket = bucketNameProvider.getOrCreateBucket(); // e.g., "3671234567"
            storage.createBucketIfNotExists(bucket);

            String basePrefix = "quotes/" + sanitize(quoteId) + "/";

            List<UploadedFileResponse> uploaded = new ArrayList<>();

            // 1) broker PDFs
            if (brokerPdfs != null) {
                for (MultipartFile f : brokerPdfs) {
                    if (f == null || f.isEmpty()) {
                        return ResponseEntity.badRequest().body(new ErrorResponse("One of the brokerPdfs is empty"));
                    }
                    if (!isPdf(f.getOriginalFilename())) {
                        return ResponseEntity.badRequest().body(new ErrorResponse("Only PDF files are allowed in brokerPdfs"));
                    }
                    String objectName = basePrefix + "broker-docs/" + ts() + "-" + sanitize(f.getOriginalFilename());
                    uploaded.add(storage.upload(f.getBytes(), bucket, objectName, "application/pdf"));
                }
            }

            // 2) census Excel files
            if (censusExcel != null) {
                for (MultipartFile f : censusExcel) {
                    if (f == null || f.isEmpty()) {
                        return ResponseEntity.badRequest().body(new ErrorResponse("One of the censusExcel files is empty"));
                    }
                    if (!isExcel(f.getOriginalFilename())) {
                        return ResponseEntity.badRequest().body(new ErrorResponse("censusExcel must be .xlsx, .xls, or .csv"));
                    }
                    String ct = guessExcelContentType(f.getOriginalFilename());
                    String objectName = basePrefix + "census/excel/" + ts() + "-" + sanitize(f.getOriginalFilename());
                    uploaded.add(storage.upload(f.getBytes(), bucket, objectName, ct));
                }
            }

            // 3) rates JSON (string -> bytes)
            if (!isBlank(ratesJson)) {
                if (!isValidJson(ratesJson)) {
                    return ResponseEntity.badRequest().body(new ErrorResponse("ratesJson is not valid JSON"));
                }
                
                String objectName = basePrefix + "rates/rates-" + ts() + ".json";
               // uploaded.add(storage.upload(ratesJson.getBytes(StandardCharsets.UTF_8), bucket, objectName,f.getOriginalFilename()));
                uploaded.add(storage.upload(manualCensusJson.getBytes(StandardCharsets.UTF_8), bucket, objectName, "application/json"));
            }

            // 4) manual census JSON (string -> bytes)
            if (!isBlank(manualCensusJson)) {
                if (!isValidJson(manualCensusJson)) {
                    return ResponseEntity.badRequest().body(new ErrorResponse("manualCensusJson is not valid JSON"));
                }
                String objectName = basePrefix + "census/manual/census-manual-" + ts() + ".json";
                uploaded.add(storage.upload(manualCensusJson.getBytes(StandardCharsets.UTF_8), bucket, objectName, "application/json"));
            }

            if (uploaded.isEmpty()) {
                return ResponseEntity.badRequest().body(new ErrorResponse(
                        "No artifacts received. Provide at least one of: brokerPdfs, censusExcel, ratesJson, manualCensusJson"));
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("bucket", bucket);
            result.put("quoteId", quoteId);
            result.put("uploaded", uploaded);

            return ResponseEntity.status(HttpStatus.CREATED).body(result);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Upload failed: " + e.getMessage()));
        }
    }

    // --- helpers ---

    private static boolean isPdf(String name) {
        return name != null && name.toLowerCase().endsWith(".pdf");
    }

    private static boolean isExcel(String name) {
        if (name == null) return false;
        String n = name.toLowerCase();
        return n.endsWith(".xlsx") || n.endsWith(".xls") || n.endsWith(".csv");
    }

    private static String guessExcelContentType(String name) {
        String n = name.toLowerCase();
        if (n.endsWith(".xlsx")) return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        if (n.endsWith(".xls"))  return "application/vnd.ms-excel";
        if (n.endsWith(".csv"))  return "text/csv";
        return "application/octet-stream";
    }

    private static String sanitize(String s) {
        return s == null ? "" : s.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }

    private static String ts() {
        return DateTimeFormatter.ofPattern("yyyyMMdd-HHmmssSSS").toString();
    }

    private static boolean isValidJson(String json) {
        try {
            new com.fasterxml.jackson.databind.ObjectMapper().readTree(json);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public record ErrorResponse(String message) {}
    
       
    
}
