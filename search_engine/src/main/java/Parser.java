import org.jsoup.Jsoup;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class Parser {
    private final ArrayList<File> htmlFiles = new ArrayList<>();
    private final ArrayList<DocInfo> docInfos = new ArrayList<>();
    private final Object lock = new Object();

    public static void main(String[] args) throws Exception{
        Parser parser = new Parser();
        parser.run();
    }

    public void run() throws Exception{
        enumFiles();
        System.out.printf("共%d份html文档加载完成，开始解析文件内容\n", htmlFiles.size());
        parseHtml();
        System.out.printf("共%d份文档解析完成，开始制作正排索引\n", docInfos.size());

        Index index = new Index();
        index.makeForwardIndex(docInfos);
        System.out.println("正排索引制作完成，开始制作倒排索引");
        index.makeInvertedIndex(docInfos);
        System.out.println("倒排索引制作完成");

        ArrayList<ForwardIndexItem> forwardIndex = index.getForwardIndex();
        HashMap<String, ArrayList<InvertedIndexItem>> invertedIndex = index.getInvertedIndex();
        for(Map.Entry<String, ArrayList<InvertedIndexItem>> entry: invertedIndex.entrySet()){
            System.out.println(entry.getKey());
            for(InvertedIndexItem invertedIndexItem: entry.getValue()){
                System.out.printf("[fileName]: %s, [fileId]: %d, [weight]: %d\n", forwardIndex.get(invertedIndexItem.getFileId()).getTitle(), invertedIndexItem.getFileId(), invertedIndexItem.getWeight());
            }
        }
    }

    //收集所有文件
    private void enumFiles(){
        String filePath = Constants.FILE_PATH;
        File root = new File(filePath);
        Queue<File> buf = new LinkedList<>();
        buf.offer(root);

        while(!buf.isEmpty()){
            File top = buf.poll();
            File[] files = top.listFiles();
            if(files == null) continue;
            for(File item: files){
                if(item.isDirectory()){
                    buf.offer(item);
                }
                else{
                    String fileName = item.getName();
                    if(fileName.endsWith(".html")){
                        htmlFiles.add(item);
                    }
                }
            }
        }
    }

    //解析 html 文件
    public void parseHtml(){
        ExecutorService executorService = Executors.newFixedThreadPool(10);

        CountDownLatch countDownLatch = new CountDownLatch(htmlFiles.size());
        for(int i = 0; i < htmlFiles.size(); i++){
            File file = htmlFiles.get(i);
            executorService.submit(() -> {
                try{
                    synchronized (lock){
                        docInfos.add(new DocInfo(parseTitle(file), parseUrl(file), parseContent(file)));
                        System.out.printf("[%s]，解析第%d份文档\n", Thread.currentThread(), docInfos.size());
                    }
                }
                catch(Exception e){
                    e.printStackTrace();
                }
                finally {
                    countDownLatch.countDown();
                }
            });
        }
        try{
            countDownLatch.await();
        }
        catch(Exception e){
            System.out.println(e);
        }
        executorService.shutdown();
    }

    //解析出标题
    public String parseTitle(File file){
        return file.getName().substring(0, file.getName().length() - 5);
    }

    //解析出 url
    public String parseUrl(File file){
        //本地目录：C:/data/html-book-20250209/reference/en/cpp/error/error_code/default_error_condition.html
        //远端url：https://en.cppreference.com/cpp/error/error_code/default_error_condition
        return Constants.REMOTE_URL_PREFIX + file.getAbsolutePath().substring(Constants.FILE_PATH.length(), file.getAbsolutePath().length() - 5);
    }

    //解析出正文
    public String parseContent(File file) throws IOException{
        org.jsoup.nodes.Document document = Jsoup.parse(file);
        return document.body().text();
        /*
        boolean isCopy = true;
        StringBuilder content = new StringBuilder();
        try(BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8), 2048)){
            while(true){
                int item = bufferedReader.read();
                if(item == -1){
                    break;
                }
                char ch = (char)item;
                if(isCopy){
                    if(ch == '<'){
                        isCopy = false;
                        continue;
                    }
                    if(ch == '\n' || ch == '\r') continue;
                    content.append(ch);
                }
                else{
                    if(ch == '>'){
                        isCopy = true;
                    }
                }
            }
        }
        catch(Exception e){
            System.out.println(e.getMessage());
        }
        return content.toString();*/
    }
}
