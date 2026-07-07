package com.hbird.common.utils.oss;

/**
 * @author XuXy
 */
public class FileConstant {

    public static final String CLASS_RECORD_TYPE = "pdf";
    public static final String VIDEO_TYPE = "video";
    /**
     * 忽略的上传文件目录
     */
    public static final String CACHE = "/cache/";
    public static final String TEMP = "/temp/";
    public static final String MD = "/md/";


    public static class FileType {
        public static final String JPG = ".jpg";
        public static final String JPEG = ".jpeg";

        public static final String BMP = ".bmp";

        public static final String GIF = ".gif";

        public static final String PNG = ".png";

        public static final String HTML = ".html";

        public static final String TXT = ".txt";

        public static final String VSD = ".vsd";

        public static final String PPTX = ".pptx";

        public static final String PPT = ".ppt";

        public static final String DOCX = ".docx";

        public static final String DOC = ".doc";

        public static final String XML = ".xml";

        public static final String JSON = ".json";

        public static final String MD = ".md";

        public static final String XLSX = ".xlsx";

        public static final String XLS = ".xls";

        public static final String ZIP = ".zip";

        public static final String MP4 = ".mp4";
    }

    public static class ContentType {
        public static final String JPG = "image/jpeg";

        public static final String PNG = "image/png";

        public static final String GIF = "image/gif";

        public static final String BMP = "image/bmp";

        public static final String PDF = "application/pdf";

        public static final String JSON = "application/json";

        public static final String DOC = "application/msword";

        public static final String XLS = "application/vnd.ms-excel";
    }

    public static class FileUpload {
        public static final String OSS = "oss";
        public static final String COS = "cos";
        public static final String LOCAL = "local";
        public static final String MODE_DATABASE = "dataBase";
        public static final String MODE_FILE = "file";
    }

}
