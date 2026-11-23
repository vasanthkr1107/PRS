package com.pugazhtex.dto;

import com.pugazhtex.model.Category;
import jakarta.validation.constraints.NotBlank;

public class CategoryDto {

    public static class CategoryResponse {
        private String id;
        private String label;
        private String description;
        private String bannerImage;
        private Integer displayOrder;

        public CategoryResponse() {}

        public CategoryResponse(Category c) {
            this.id = c.getId();
            this.label = c.getLabel();
            this.description = c.getDescription();
            this.bannerImage = c.getBannerImage();
            this.displayOrder = c.getDisplayOrder();
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getBannerImage() { return bannerImage; }
        public void setBannerImage(String bannerImage) { this.bannerImage = bannerImage; }

        public Integer getDisplayOrder() { return displayOrder; }
        public void setDisplayOrder(Integer displayOrder) { this.displayOrder = displayOrder; }
    }

    public static class CategoryUpsertRequest {
        @NotBlank(message = "Category id is required")
        private String id;

        @NotBlank(message = "Category label is required")
        private String label;

        private String description;
        private String bannerImage;
        private Integer displayOrder = 0;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getBannerImage() { return bannerImage; }
        public void setBannerImage(String bannerImage) { this.bannerImage = bannerImage; }

        public Integer getDisplayOrder() { return displayOrder; }
        public void setDisplayOrder(Integer displayOrder) { this.displayOrder = displayOrder; }
    }
}
