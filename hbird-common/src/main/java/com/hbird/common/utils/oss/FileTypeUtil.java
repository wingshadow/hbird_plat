package com.hbird.common.utils.oss;

/**
 * @program: yc-oa-all
 * @description:
 * @author: zhb
 * @create: 2024-03-09 10:16
 */
public class FileTypeUtil {

    public static String getFileType(String contentType) {
        if(FileConstant.ContentType.JPG.equalsIgnoreCase(contentType)){
            return "jpg";
        }
        if(FileConstant.ContentType.PNG.equalsIgnoreCase(contentType)){
            return "png";
        }
        if(FileConstant.ContentType.GIF.equalsIgnoreCase(contentType)){
            return "gif";
        }
        if(FileConstant.ContentType.PDF.equalsIgnoreCase(contentType)){
            return "pdf";
        }
        if(FileConstant.ContentType.XLS.equalsIgnoreCase(contentType)){
            return "xls";
        }
        if(FileConstant.ContentType.DOC.equalsIgnoreCase(contentType)){
            return "doc";
        }
        if(FileConstant.ContentType.JSON.equalsIgnoreCase(contentType)){
            return "json";
        }
        return "";
    }
}
