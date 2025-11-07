package com.example.gcsupload.bean;


public class UploadedFileResponse {
	 private String bucket;
	    public String getBucket() {
		return bucket;
	}
	 public void setBucket(String bucket) {
		 this.bucket = bucket;
	 }
	 public String getKey() {
		 return key;
	 }
	 public void setKey(String key) {
		 this.key = key;
	 }
	 public String getUrl() {
		 return url;
	 }
	 public void setUrl(String url) {
		 this.url = url;
	 }
	 public long getSize() {
		 return size;
	 }
	 public void setSize(long size) {
		 this.size = size;
	 }
	 public String getContentType() {
		 return contentType;
	 }
	 public void setContentType(String contentType) {
		 this.contentType = contentType;
	 }
		private String key;        // object name
	    private String url;        // signed URL or gs:// / s3://
	    private long size;
	    private String contentType;
}
