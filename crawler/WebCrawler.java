package info.kgeorgiy.ja.dolia.crawler;

import info.kgeorgiy.java.advanced.crawler.*;

import java.io.IOException;
import java.net.MalformedURLException;
import java.util.*;
import java.util.concurrent.*;

/**
 * Can be used for crawling web pages or files.
 */
public class WebCrawler implements Crawler, NewCrawler {
    private final Downloader downloader;
    private final ExecutorService downloadExecutor;
    private final ExecutorService extractExecutor;
    private final IOException EMPTY_IO_EXCEPTION = new IOException();

    /** Creates new WebCrawler
     *
     * @param downloader downloader by that will be downloading pages or files.
     * @param downloaders number of maximum threads that can be used for downloading pages or files.
     * @param extractors number of maximum threads that can be used for extracting links from {@link Document}
     * @param perHost number of maximum threads for one host (unused because {@code perHost} <= {@code downloaders})
     */
    public WebCrawler(Downloader downloader, int downloaders, int extractors, int perHost) {
        this.downloader = downloader;
        downloadExecutor = Executors.newFixedThreadPool(downloaders);
        extractExecutor = Executors.newFixedThreadPool(extractors);
    }

    private void download(String url, int depth, ConcurrentMap<String,
            IOException> visits, List<String> excludes) {
        Set<String> set = ConcurrentHashMap.newKeySet();
        set.add(url);

        while (!set.isEmpty()) {
            Set<String> setCopy = Set.copyOf(set);
            set.clear();
            Phaser phaser = new Phaser(1);
            for (String s : setCopy) {
                addDownload(s, depth, visits, phaser, excludes, set);
            }
            phaser.arriveAndAwaitAdvance();
            depth--;
        }
    }

    private void addDownload(String url, int depth, ConcurrentMap<String,
            IOException> visits, Phaser phaser, List<String> excludes, Set<String> set) {
        phaser.register();
        downloadExecutor.execute(() -> {
            if (visits.putIfAbsent(url, EMPTY_IO_EXCEPTION) == null) {
                try {
                    try {
                        String host = URLUtils.getHost(url);
                        for (String subs : excludes) {
                            if (host.contains(subs)) {
                                visits.remove(url);
                                phaser.arrive();
                                return;
                            }
                        }
                    } catch (MalformedURLException ignored) {}

                    Document document = downloader.download(url);
                    if (depth != 1) {
                        addExtract(url, document, phaser, set);
                    } else {
                        phaser.arrive();
                    }
                } catch (IOException e) {
                    visits.put(url, e);
                    phaser.arrive();
                }
            } else {
                phaser.arrive();
            }
        });
    }

    private void addExtract(String oldUrl, Document document, Phaser phaser, Set<String> set) {
        extractExecutor.execute(() -> {
            try {
                set.addAll(document.extractLinks());
            } catch (IOException e) {
                System.err.println("can't extract document links from " + oldUrl + "\n" + e.getMessage());
            }
            phaser.arrive();
        });
    }

    /**
     * @param url url of webpage or file.
     * @param depth download depth.
     * @param excludes hosts containing one of given substrings are ignored.
     * @return {@link Result} with all visited pages and errors.
     *
     * @throws IllegalArgumentException if {@code depth} < 1
     * @throws IllegalStateException if webCrawler closed already.
     */
    @Override
    public Result download(String url, int depth, List<String> excludes) {
        if (depth < 1) {
            throw new IllegalArgumentException("depth must be >= 1");
        }

        if (extractExecutor.isShutdown() || downloadExecutor.isShutdown()) {
            close();
            throw new IllegalStateException("WebCrawler closed already");
        }

        ConcurrentMap<String, IOException> concurrentMap = new ConcurrentHashMap<>();
        download(url, depth, concurrentMap, excludes);

        List<String> list = new ArrayList<>();
        Map<String, IOException> map = new HashMap<>();
        for (Map.Entry<String, IOException> entry : concurrentMap.entrySet()) {
            if (entry.getValue() == EMPTY_IO_EXCEPTION) {
                list.add(entry.getKey());
            } else {
                map.put(entry.getKey(), entry.getValue());
            }
        }

        return new Result(list, map);
    }

    /**
     * Closing WebCrawler's {@link ExecutorService}s. If you'll try to use download after close, you will get exception.
     *
     * @throws IllegalStateException if WebCrawler is already closed.
     */
    @Override
    public void close() {
        //note -- эти проверки не требуются\
            downloadExecutor.close();
            extractExecutor.close();
    }

    private static int checkArgument(String[] args, int index, int defaultValue) {
        if (args.length > index && args[index] != null) {
            return Integer.parseInt(args[index]);
        }
        return defaultValue;
    }

    /**
     * @param args contains arguments for download in the next structure: WebCrawler url [depth [downloads [extractors [perHost]]]]
     */
    public static void main(String[] args) {
        //note -- стоит добавить проверку аргументов на количество и на то что сам args не null, а также
        //требуется таки запустить обход.
        if (args == null || args.length > 5 || args.length == 0) {
            System.err.println("incorrect count of arguments, please try again");
            return;
        }
        int depth , downloaders, extractors, perHost;
        try {
            depth = checkArgument(args, 1, 2);
            downloaders = checkArgument(args, 2, 1);
            extractors = checkArgument(args, 3, 1);
            perHost = checkArgument(args, 4, 1);
        } catch (NumberFormatException e) {
            System.err.println("incorrect arguments,\n" + e.getMessage() + "\nplease try again");
            return;
        }
        try {
            Downloader localDownloader = new CachingDownloader(0.1);
            try (WebCrawler webCrawler = new WebCrawler(localDownloader, downloaders, extractors, perHost)){
                Result result = webCrawler.download(args[0], depth);
                System.out.println(result.getDownloaded());
                System.out.println(result.getErrors());
            } catch (IllegalArgumentException e) {
                System.err.println("incorrect arguments,\n" + e.getMessage() + "\nplease try again");
            }
        } catch (IOException e) {
            System.err.println("can't download default downloader\n" + e.getMessage());
        }
    }
}
