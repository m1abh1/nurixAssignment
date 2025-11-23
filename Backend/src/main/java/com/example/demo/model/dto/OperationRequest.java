package com.example.demo.model.dto;

import com.example.demo.model.enums.OperationType;
import lombok.Data;


@Data
public class OperationRequest {


    private OperationType operation;

    private String input;
}


