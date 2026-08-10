import lombok.Data;
import lombok.Getter;
import org.ansj.domain.Result;
import org.ansj.domain.Term;
import org.ansj.splitWord.analysis.ToAnalysis;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

@Getter
public class Index {
    //正排索引 fileId(下标) -> fileContent
    private ArrayList<DocInfo> forwardIndex = new ArrayList<>();

    //倒排索引 word -> fileId + weight...
    private HashMap<String, HashMap<Integer, InvertedIndexItem>> invertedIndex = new HashMap<>();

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
                HashMap<Integer, InvertedIndexItem> items = invertedIndex.get(word);

                if(items.containsKey(fileId)){
                    items.get(fileId).setWeight(items.get(fileId).getWeight() + weight);
                }
                else{
                    items.put(fileId, new InvertedIndexItem(fileId, weight));
                }
            }
            else{
                HashMap<Integer, InvertedIndexItem> items = new HashMap<>();

                InvertedIndexItem invertedIndexItem = new InvertedIndexItem();
                invertedIndexItem.setWeight(weight);
                invertedIndexItem.setFileId(fileId);
                items.put(fileId, invertedIndexItem);

                invertedIndex.put(word, items);
            }
        }
    }

    //储存索引
    public boolean save(){
        File forwardIndexFile = new File("./index/forward.txt");
        File invertedIndexFile = new File("./index/inverted.txt");

        if(forwardIndexFile.exists()){
            forwardIndexFile.delete();
        }
        if(invertedIndexFile.exists()){
            invertedIndexFile.delete();
        }

        ObjectMapper objectMapper = new ObjectMapper();
        try(FileOutputStream fOut = new FileOutputStream(forwardIndexFile); FileOutputStream iOut = new FileOutputStream(invertedIndexFile)){
            objectMapper.writeValue(fOut, forwardIndex);
            objectMapper.writeValue(iOut, invertedIndex);
        }
        catch(IOException e){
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
        try(FileInputStream fIn = new FileInputStream(forwardIndexFile); FileInputStream iIn = new FileInputStream(invertedIndexFile)){
            forwardIndex = objectMapper.readValue(forwardIndexFile, new TypeReference<ArrayList<DocInfo>>(){});
            invertedIndex = objectMapper.readValue(invertedIndexFile, new TypeReference<HashMap<String, HashMap<Integer, InvertedIndexItem>>>(){});
        }
        catch(IOException e){
            e.printStackTrace();
        }
        return true;
    }
}
