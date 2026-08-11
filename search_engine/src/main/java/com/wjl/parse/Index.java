package com.wjl.parse;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wjl.entity.DocInfo;
import lombok.Getter;
import org.ansj.domain.Result;
import org.ansj.domain.Term;
import org.ansj.splitWord.analysis.ToAnalysis;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

@Component
@Getter
public class Index {
    //正排索引 fileId(下标) -> fileContent
    private ArrayList<DocInfo> forwardIndex = new ArrayList<>();

    //倒排索引 word -> fileId + weight...
    private HashMap<String, HashMap<Integer, Integer>> invertedIndex = new HashMap<>();

    //检查分词合法性
    private boolean hasBrokenSurrogate(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);

            if (Character.isHighSurrogate(c)) {
                if (i + 1 >= s.length() ||
                        !Character.isLowSurrogate(s.charAt(i + 1))) {
                    return true;
                }
                i++;
            } else if (Character.isLowSurrogate(c)) {
                return true;
            }
        }

        return false;
    }

    //制作正排索引
    public void makeForwardIndex(ArrayList<DocInfo> docInfos){
        for(DocInfo docInfo: docInfos){
            forwardIndex.add(new DocInfo(docInfo.getTitle(), docInfo.getUrl(), docInfo.getContent()));
        }
    }

    //制作倒排索引
    public void makeInvertedIndex(ArrayList<DocInfo> docInfos){
        for(int i = 0; i < docInfos.size(); i++){
            System.out.printf("\r制作第%d份索引(%d)", i + 1, docInfos.size());
            DocInfo docInfo = docInfos.get(i);

            String content = docInfo.getContent();
            String title = docInfo.getTitle();

            split(title, 10, i); //分割标题
            split(content, 1, i); //分割正文
        }
        System.out.println();
    }

    private void split(String content, int weight, int fileId){
        //分割正文
        Result retContent = ToAnalysis.parse(content);
        List<Term> termsContent = retContent.getTerms();
        for(Term term: termsContent){
            String word = term.getName(); //一个词
            if(hasBrokenSurrogate(word)){
                continue;
            }
            if(invertedIndex.containsKey(word)){
                HashMap<Integer, Integer> items = invertedIndex.get(word);

                if(items.containsKey(fileId)){
                    items.put(fileId, items.get(fileId) + weight);
                }
                else{
                    items.put(fileId, weight);
                }
            }
            else{
                HashMap<Integer, Integer> items = new HashMap<>();
                items.put(fileId, weight);

                invertedIndex.put(word, items);
            }
        }
    }

    //储存索引
    public boolean save(){
        File index = new File("./index");
        index.mkdirs();

        File forwardIndexFile = new File("./index/forward.txt");
        File invertedIndexFile = new File("./index/inverted.txt");

        if(forwardIndexFile.exists()){
            forwardIndexFile.delete();
        }
        if(invertedIndexFile.exists()){
            invertedIndexFile.delete();
        }

        ObjectMapper objectMapper = new ObjectMapper();
        try{
            objectMapper.writeValue(forwardIndexFile, forwardIndex);
            objectMapper.writeValue(invertedIndexFile, invertedIndex);
        }
        catch(Exception e){
            e.printStackTrace();
        }
        return true;
    }

    //加载索引
    public boolean load(){
        forwardIndex.clear();
        invertedIndex.clear();
        File forwardIndexFile = new File("./index/forward.txt");
        File invertedIndexFile = new File("./index/inverted.txt");
        if(!forwardIndexFile.exists() || !invertedIndexFile.exists()){
            return false;
        }

        ObjectMapper objectMapper = new ObjectMapper();
        try{
            forwardIndex = objectMapper.readValue(forwardIndexFile, new TypeReference<ArrayList<DocInfo>>(){});
            invertedIndex = objectMapper.readValue(invertedIndexFile, new TypeReference<HashMap<String, HashMap<Integer, Integer>>>(){});
        }
        catch(Exception e){
            e.printStackTrace();
        }
        return true;
    }
}
