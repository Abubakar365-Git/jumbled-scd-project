package com.example.jumbled.core;

import java.util.List;

public interface MovePlanner {
    List<MoveProposal> plan(String instruction, List<String> availableFiles);
}