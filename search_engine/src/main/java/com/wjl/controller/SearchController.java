package com.wjl.controller;

import com.wjl.entity.Result;
import com.wjl.parse.Parser;
import com.wjl.search.Search;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/search")
public class SearchController {
    @Autowired
    Parser parser;
    @Autowired
    Search search;

    @RequestMapping("/search")
    public List<Result> search(@RequestParam("query") String query){
        return search.search(query);
    }
}
