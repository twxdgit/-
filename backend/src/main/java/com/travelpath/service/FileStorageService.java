package com.travelpath.service;

import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
 
public interface FileStorageService {
    String storeFile(MultipartFile file) throws IOException;
    void deleteFile(String fileName) throws IOException;
    byte[] loadFileAsBytes(String fileName) throws IOException;
} 