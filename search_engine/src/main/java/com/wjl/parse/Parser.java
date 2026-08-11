package com.wjl.parse;

import com.wjl.constants.Constants;
import com.wjl.entity.DocInfo;
import com.wjl.search.Search;
import org.jsoup.Jsoup;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

@Component
public class Parser {
    private final ArrayList<File> htmlFiles = new ArrayList<>();
    private final ArrayList<DocInfo> docInfos = new ArrayList<>();
    private final Object lock = new Object();

    @Autowired
    Index index;
    @Autowired
    Search search;

    @Autowired
    private org.springframework.core.env.Environment environment;

    @PostConstruct
    public void init(){
        System.out.printf("是否重新制作索引？1.加载旧有文件 2.重新制作索引\n>>");
        Scanner scanner = new Scanner(System.in);
        int option = Integer.parseInt(scanner.nextLine());

        System.out.println(option);
        if(option == 2){
            enumFiles();
            System.out.printf("共%d份html文档加载完成，开始解析文件内容\n", htmlFiles.size());
            parseHtml();
            System.out.printf("共%d份文档解析完成，开始制作正排索引\n", docInfos.size());

            index.makeForwardIndex(docInfos);
            System.out.println("正排索引制作完成，开始制作倒排索引");
            index.makeInvertedIndex(docInfos);
            System.out.println("倒排索引制作完成");

            if(index.save()){
                System.out.println("索引文件保存成功");
            }
            else{
                System.out.println("索引文件保存失败");
            }
        }
        else if(option == 1){
            if(index.load()){
                System.out.println("加载索引文件成功");
            }
            else{
                System.out.println("加载索引文件失败");
            }
        }
        else{
            System.out.println("未定义的选择");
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
                        System.out.printf("\r[%s]，解析第%d份文档", Thread.currentThread(), docInfos.size());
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
            System.out.println();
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
        String url =  Constants.REMOTE_URL_PREFIX + file.getAbsolutePath().substring(Constants.FILE_PATH.length(), file.getAbsolutePath().length() - 5);
        url = url.replace("\\", "/");
        return url;
    }

    //解析出正文
    public String parseContent(File file) throws IOException{
        org.jsoup.nodes.Document document = Jsoup.parse(file);
        return document.body().text();
    }
}
