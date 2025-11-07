package com.example.gcsupload.service;

import com.google.cloud.documentai.v1.*;
import com.google.protobuf.util.JsonFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.google.cloud.documentai.v1.Document;
import com.google.cloud.documentai.v1.DocumentProcessorServiceClient;
import com.google.cloud.documentai.v1.DocumentProcessorServiceSettings;
import com.google.cloud.documentai.v1.ProcessRequest;
import com.google.cloud.documentai.v1.ProcessResponse;
import com.google.cloud.documentai.v1.RawDocument;
import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.Bucket;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import com.google.protobuf.ByteString;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import java.io.IOException;
import java.util.*;

@Service
public class FormExtractionService {

    @Value("${docai.project-id}")
    private String projectId;

    @Value("${docai.location}")
    private String location;

    @Value("${docai.processor-id}")
    private String processorId;
    
    private static String bucketName = "kamal-docai-bucket1";
    
    //private static String objectName = "uploads/e71718ee-a02f-4362-99e1-739221160f76-intake-form.pdf";
    private static String objectName = "uploads/64eb590e-5583-4b2e-a305-8d713ffaf127-Employee_Census_Sample.pdf";
    
    private String filePath = "gs://kamal-docai-bucket1/uploads/e71718ee-a02f-4362-99e1-739221160f76-intake-form.pdf";
	private final static Storage storage = StorageOptions.getDefaultInstance().getService();

    
    public static void main(String[] args)
    	      throws IOException, InterruptedException, ExecutionException, TimeoutException {
    	    // TODO(developer): Replace these variables before running the sample.
    	    String projectId = "docaipoc-476202";
    	    String location = "us"; // Format is "us" or "eu".
    	   // String processorId = "403a4ee183a6970b";
    	    String processorId = "68b5423590e2cfbe";
    	    String filePath = "gs://kamal-docai-bucket1/uploads/64eb590e-5583-4b2e-a305-8d713ffaf127-Employee_Census_Sample.pdf";
    	    extractFields(projectId, location, processorId, filePath);
    	    
    	        	  }
    
    public static void extractFields(
    	      String projectId, String location, String processorId, String filePath)
    	      throws IOException, InterruptedException, ExecutionException, TimeoutException {
    	 // Initialize client that will be used to send requests. This client only needs
        // to be created
        // once, and can be reused for multiple requests. After completing all of your
        // requests, call
        // the "close" method on the client to safely clean up any remaining background
        // resources.
        String endpoint = String.format("%s-documentai.googleapis.com:443", location);
        DocumentProcessorServiceSettings settings =
            DocumentProcessorServiceSettings.newBuilder().setEndpoint(endpoint).build();
        try (DocumentProcessorServiceClient client = DocumentProcessorServiceClient.create(settings)) {
          // The full resource name of the processor, e.g.:
          // projects/project-id/locations/location/processor/processor-id
          // You must create new processors in the Cloud Console first
          String name =
              String.format("projects/%s/locations/%s/processors/%s", projectId, location, processorId);
          
          Blob blob = storage.get(bucketName, objectName);
          // Read the file.
          byte[] fileBytes = blob.getContent();

          // Convert the image data to a Buffer and base64 encode it.
          ByteString content = ByteString.copyFrom(fileBytes);

          RawDocument document =
              RawDocument.newBuilder().setContent(content).setMimeType("application/pdf").build();

          // Configure the process request.
          ProcessRequest request =
              ProcessRequest.newBuilder().setName(name).setRawDocument(document).build();

          // Recognizes text entities in the PDF document
          ProcessResponse result = client.processDocument(request);
          Document documentResponse = result.getDocument();

          // Get all of the document text as one big string
          String text = documentResponse.getText();

          // Read the text recognition output from the processor
          System.out.println("The document contains the following paragraphs:");
          Document.Page firstPage = documentResponse.getPages(0);
          List<Document.Page.Paragraph> paragraphs = firstPage.getParagraphsList();

          for (Document.Page.Paragraph paragraph : paragraphs) {
            String paragraphText = getText(paragraph.getLayout().getTextAnchor(), text);
            System.out.printf("Paragraph text:\n%s\n", paragraphText);
          }
        }
      }

      // Extract shards from the text field
      private static String getText(Document.TextAnchor textAnchor, String text) {
        if (textAnchor.getTextSegmentsList().size() > 0) {
          int startIdx = (int) textAnchor.getTextSegments(0).getStartIndex();
          int endIdx = (int) textAnchor.getTextSegments(0).getEndIndex();
          return text.substring(startIdx, endIdx);
        }
        return "[NO TEXT]";
      }

}
