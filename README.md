# C++ 参考文档离线搜索引擎

基于 **Spring Boot** 与 **倒排索引（Inverted Index）** 构建的离线搜索引擎，用于检索 `en.cppreference.com` 的 C++ 参考文档。项目离线解析本地缓存的 cppreference HTML 文档，制作正排索引与倒排索引，并提供 Web 界面按标题与正文进行加权检索。

## 功能特性

- **离线索引构建**：批量解析本地 `html-book` 离线文档，提取标题、URL 与正文内容。
- **正排索引 / 倒排索引**：文档 ID 与内容的映射、单词到文档的倒排映射，支持快速检索。
- **加权检索**：标题命中权重 ×10，正文命中权重 ×1，按总权重降序返回 Top 10 结果。
- **中文分词**：基于 `ansj_seg` 分词库，支持中英文混合查询。
- **摘要生成**：自动截取命中词附近的正文片段作为结果摘要。
- **Web 界面**：深色开发者风格，支持空状态与错误提示。

## 界面展示

### 首页

![首页](pictures/%7B287E5BCA-1742-46D0-A346-36ED6658327C%7D.png)

### 搜索结果页

![搜索结果页](pictures/%7B85B05A92-0B8D-4A01-951A-C0A30D7EAE9C%7D.png)

## 技术栈

| 技术 | 说明 |
| --- | --- |
| Java 21 | 开发语言 |
| Spring Boot 2.7.18 | Web 应用框架 |
| ansj_seg 5.1.6 | 中文分词 |
| jsoup 1.17.2 | HTML 文档解析 |
| Lombok | 实体类简化 |

## 核心模块

```
src/main/java/com/wjl
├── controller   # SearchController：对外提供检索接口
├── parse        # Parser / Index：解析文档并构建正排、倒排索引
├── search       # Search：检索逻辑与摘要生成
├── entity       # DocInfo / Result / InvertedIndexItem
└── constants    # Constants：本地文档路径与远端 URL 前缀
```

- **Parser**：递归收集本地 HTML 文件，多线程解析标题、URL 与正文。
- **Index**：构建正排索引（文档列表）与倒排索引（词 → 文档及权重）。
- **Search**：对查询进行分词，统计各文档权重并排序，生成结果摘要。

## 快速开始

1. 将 cppreference 离线文档放置于 `Constants.FILE_PATH` 指向的目录（默认 `C:\data\html-book-20250209\reference\en\cpp\`）。
2. 修改 `application.yaml` 中 `remake-index` 配置：
   - `2`：重新解析文档并制作索引；
   - `1`：加载已保存的索引文件。
3. 启动应用，浏览器访问 <http://localhost:8080/>。

## 检索接口

```
GET /search/search?query=<关键词>
```

响应示例：

```json
[
  {
    "title": "std::vector",
    "url": "https://en.cppreference.com/cpp/container/vector/vector",
    "desc": "Constructs new vector from a variety of data sources..."
  }
]
```
