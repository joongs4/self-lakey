package com.lakey.store.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "analysis_result_json")
public class AnalysisResultJsonJpo extends AnalysisResultJpo {

    @Lob
    @Column(name = "json_value", nullable = false)
    private String jsonValue;

    public String getJsonValue() { return jsonValue; }
    public void setJsonValue(String jsonValue) { this.jsonValue = jsonValue; }
}
