
package com.threads.backend.dto;

public class FitResponseDTO {

    private String shirtSize;
    private String trouserSize;
    private String fitPreference;
    private String message;

    public FitResponseDTO() {
    }

    public FitResponseDTO(
            String shirtSize,
            String trouserSize,
            String fitPreference,
            String message) {

        this.shirtSize = shirtSize;
        this.trouserSize = trouserSize;
        this.fitPreference = fitPreference;
        this.message = message;
    }

    // Getters and setters

    public String getShirtSize() {
        return shirtSize;
    }

    public void setShirtSize(String shirtSize) {
        this.shirtSize = shirtSize;
    }

    public String getTrouserSize() {
        return trouserSize;
    }

    public void setTrouserSize(String trouserSize) {
        this.trouserSize = trouserSize;
    }

    public String getFitPreference() {
        return fitPreference;
    }

    public void setFitPreference(String fitPreference) {
        this.fitPreference = fitPreference;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
