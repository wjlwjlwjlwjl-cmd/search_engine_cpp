package com.wjl.search;

import com.wjl.entity.DocInfo;
import com.wjl.entity.Result;
import com.wjl.parse.Index;
import org.ansj.domain.Term;
import org.ansj.splitWord.analysis.ToAnalysis;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.Map.Entry;

@Component
public class Search {
    @Autowired
    Index index;
    private ArrayList<DocInfo> forwardIndex = new ArrayList<>();
    private HashMap<String, HashMap<Integer, Integer>> invertedIndex = new HashMap<>();

    public List<Result> search(String query){
        long begin = System.currentTimeMillis();
        this.forwardIndex = index.getForwardIndex();
        this.invertedIndex = index.getInvertedIndex();

        class Weight {
            public int fileId;
            public int weight;
            public Weight(int fileId, int weight){
                this.fileId = fileId;
                this.weight = weight;
            }
        }
        List<Result> retList = new ArrayList<>();
        if(query.isBlank()){
            return retList;
        }
        //对搜索请求进行分词
        List<Term> terms = ToAnalysis.parse(query).getTerms();

        //获取这些词语对应的所有 Weight
        List<List<Weight>> fileInfo = new ArrayList<>();
        for(Term term: terms){
            String word = term.getName();
            if(invertedIndex.containsKey(word)){
                List<Weight> row = new ArrayList<>();
                for(Entry<Integer, Integer> entry: invertedIndex.get(word).entrySet()){
                    int fileId = entry.getKey();
                    int weight = entry.getValue();
                    Weight w = new Weight(fileId, weight);
                    row.add(w);
                }
                fileInfo.add(row);
            }
        }

        //计算每篇文档的总权重（fileId, fileWeight）
        HashMap<Integer, Integer> fileWeight = new HashMap<>();
        for(List<Weight> row: fileInfo){
            for(Weight weight: row){
                fileWeight.put(weight.fileId, fileWeight.getOrDefault(weight.fileId, 0) + weight.weight);
            }
        }

        //排序得到返回结果
        List<Weight> retTemp = new ArrayList<>();
        for(Entry<Integer, Integer> entry: fileWeight.entrySet()){
            retTemp.add(new Weight(entry.getKey(),  entry.getValue()));
        }
        retTemp.sort(new Comparator<Weight>() {
            @Override
            public int compare(Weight o1, Weight o2) {
                return o2.weight - o1.weight;
            }
        });

        //整理出返回结果
        for(int i = 0; i < Math.min(retTemp.size(), 10); i++){
            int fileId = retTemp.get(i).fileId; //文档id
            DocInfo docInfo = forwardIndex.get(fileId); //从正排索引获取正文

            String title = docInfo.getTitle();
            String url = docInfo.getUrl();
            String desc = genDesc(docInfo.getContent(), terms); //文档正文，搜索请求分词

            Result result = new Result(title, url, desc);
            retList.add(result);
        }

        long end = System.currentTimeMillis();
        System.out.println("当前查询（" + query + "）消耗" + (end - begin) + "ms");

        return retList;
    }

    public String genDesc(String content, List<Term> queryWords){
        String desc = "";
        org.ansj.domain.Result rets = ToAnalysis.parse(content);

        HashSet<String> querySet = new HashSet<>();
        for(Term term: queryWords){
            querySet.add(term.getName());
        }

        for(Term term: rets){
            String wordInDoc = term.getName();
            if(querySet.contains(wordInDoc)){
                int pos = term.getOffe(); //该字符串在原字符串里的起始下标
                String preStr = "";
                if(pos < 60){
                    preStr = content.substring(0, pos);
                }
                else{
                    preStr = content.substring(pos - 60, pos);
                }
                desc = preStr + wordInDoc;
                if(desc.length() < 150){
                    String sufStr = "";
                    pos = pos + wordInDoc.length();
                    sufStr = content.substring(pos);
                    if(sufStr.length() > 60) sufStr = sufStr.substring(0, 60);
                    desc += sufStr;
                }
                break;
            }
        }
        return desc;
    }
}
