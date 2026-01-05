package com.sid.project.personal_space.model;

import java.io.Serializable;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

public class VaultDocument implements Serializable {
    private String docId;
    private String userId;
    private String title;
    private String category;
    private Map<String, String> data;
    private Date dateOfCreation;
    private Date dateOfModification;

    public VaultDocument(String docId, String userId, String title, String category, Map<String, String> data, Date dateOfCreation) {
        this.docId = docId;
        this.userId = userId;
        this.title = title;
        this.category = category;
        this.data = new LinkedHashMap<>(data);
        this.dateOfCreation = dateOfCreation;
        this.dateOfModification = dateOfCreation; // Initially same as creation date
    }

    public String getDocId() {
        return docId;
    }

    public void setDocId(String docId) {
        this.docId = docId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Map<String, String> getData() {
        return data;
    }

    public void setData(Map<String, String> data) {
        this.data = data;
    }

    public Date getDateOfCreation() {
        // This is a safeguard. In a properly formed document, this should never be null.
        if (dateOfCreation == null) {
            return new Date();
        }
        return dateOfCreation;
    }

    public void setDateOfCreation(Date dateOfCreation) {
        this.dateOfCreation = dateOfCreation;
    }

    public Date getDateOfModification() {
        if (dateOfModification != null) {
            return dateOfModification;
        }
        // Fallback to creation date for older documents.
        // The getter for dateOfCreation is already null-safe.
        return getDateOfCreation();
    }

    public void setDateOfModification(Date dateOfModification) {
        this.dateOfModification = dateOfModification;
    }
}
