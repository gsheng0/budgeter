package com.budgeter.service;

import java.io.IOException;
import java.util.List;

public interface GoogleSheetsService {
    List<List<Object>> readRows(String range) throws IOException;
    void appendRows(String range, List<List<Object>> rows) throws IOException;
    void updateRows(String range, List<List<Object>> rows) throws IOException;
}
