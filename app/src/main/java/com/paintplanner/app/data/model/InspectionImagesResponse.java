package com.paintplanner.app.data.model;

import java.util.List;

public class InspectionImagesResponse {
    private String status;
    private List<InspectionImage> images;

    public String getStatus() {
        return status;
    }

    public List<InspectionImage> getImages() {
        return images;
    }

    public static class InspectionImage {
        private String image_path;
        private String image_type;

        public String getImagePath() {
            return image_path;
        }

        public String getImageType() {
            return image_type;
        }
    }
}
