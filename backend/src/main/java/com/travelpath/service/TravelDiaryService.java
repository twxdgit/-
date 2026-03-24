package com.travelpath.service;

import com.travelpath.model.TravelDiary;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface TravelDiaryService {
    List<TravelDiary> getAllDiaries() throws IOException;
    List<TravelDiary> searchDiaries(String keyword) throws IOException;
    TravelDiary createDiary(TravelDiary diary, List<MultipartFile> images, List<MultipartFile> videos) throws IOException;
    TravelDiary getDiary(Long id) throws IOException;
    void deleteDiary(Long id) throws IOException;
    void writeDiariesToFile(List<TravelDiary> diaries) throws IOException;
}