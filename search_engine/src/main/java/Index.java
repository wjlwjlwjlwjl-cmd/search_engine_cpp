import lombok.Data;
import lombok.Getter;
import org.ansj.domain.Result;
import org.ansj.domain.Term;
import org.ansj.splitWord.analysis.ToAnalysis;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

@Getter
public class Index {
    //正排索引 fileId(下标) -> fileContent
    private final ArrayList<ForwardIndexItem> forwardIndex = new ArrayList<>();

    //倒排索引 word -> fileId + weight...
    private final HashMap<String, ArrayList<InvertedIndexItem>> invertedIndex = new HashMap<>();

    //制作正排索引
    public void makeForwardIndex(ArrayList<DocInfo> docInfos){
        for(DocInfo docInfo: docInfos){
            forwardIndex.add(new ForwardIndexItem(docInfo.getTitle(), docInfo.getContent()));
        }
    }

    //制作倒排索引
    public void makeInvertedIndex(ArrayList<DocInfo> docInfos){
        for(int i = 0; i < docInfos.size(); i++){
            System.out.println(i);
            DocInfo docInfo = docInfos.get(i);

            int fileId = i;
            String content = docInfo.getContent();
            String title = docInfo.getTitle();

            //分割标题
            Result retTitle = ToAnalysis.parse(title);
            List<Term> termsTitle = retTitle.getTerms();
            for(Term term: termsTitle){
                String word = term.getName(); //一个词
                if(invertedIndex.containsKey(word)){
                    ArrayList<InvertedIndexItem> items = invertedIndex.get(word);

                    boolean flag = false;
                    for(InvertedIndexItem invertedIndexItem: items){
                        if(invertedIndexItem.getFileId() == fileId){
                            invertedIndexItem.setWeight(invertedIndexItem.getWeight() + 10);
                            flag = true;
                        }
                    }
                    if(!flag){
                        InvertedIndexItem invertedIndexItem = new InvertedIndexItem();
                        invertedIndexItem.setFileId(fileId);
                        invertedIndexItem.setWeight(10);
                        items.add(invertedIndexItem);
                    }
                }
                else{
                    ArrayList<InvertedIndexItem> items = new ArrayList<>();

                    InvertedIndexItem invertedIndexItem = new InvertedIndexItem();
                    invertedIndexItem.setWeight(10);
                    invertedIndexItem.setFileId(i);
                    items.add(invertedIndexItem);

                    invertedIndex.put(word, items);
                }
            }


            //分割正文
            Result retContent = ToAnalysis.parse(content);
            List<Term> termsContent = retContent.getTerms();
            for(Term term: termsContent){
                String word = term.getName(); //一个词
                if(invertedIndex.containsKey(word)){
                    ArrayList<InvertedIndexItem> items = invertedIndex.get(word);

                    boolean flag = false;
                    for(InvertedIndexItem invertedIndexItem: items){
                        if(invertedIndexItem.getFileId() == fileId){
                            invertedIndexItem.setWeight(invertedIndexItem.getWeight() + 1);
                            flag = true;
                        }
                    }
                    if(!flag){
                        InvertedIndexItem invertedIndexItem = new InvertedIndexItem();
                        invertedIndexItem.setFileId(i);
                        invertedIndexItem.setWeight(1);
                        items.add(invertedIndexItem);
                    }
                }
                else{
                    ArrayList<InvertedIndexItem> items = new ArrayList<>();

                    InvertedIndexItem invertedIndexItem = new InvertedIndexItem();
                    invertedIndexItem.setWeight(1);
                    invertedIndexItem.setFileId(i);
                    items.add(invertedIndexItem);

                    invertedIndex.put(word, items);
                }
            }
        }
    }

    //储存索引

    //加载索引
}
