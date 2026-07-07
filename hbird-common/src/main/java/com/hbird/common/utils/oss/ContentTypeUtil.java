package com.hbird.common.utils.oss;

import cn.hutool.core.util.StrUtil;

/**
 * <pre></pre>
 *
 * @author Dawn
 * @create 5-14 0014 下午 01:32
 * @project study-root
 **/
public class ContentTypeUtil {

    //private static final String regex = "data:(.+?);base64";

    /**
     * 根据base64获得图片类型
     *
     * @param base64 包含  data:image/png;base64, 前缀的base64字符串
     * @return png
     */
    public static String getBase64FileSuffix(String base64) {
        String start = base64.substring(0, 50);
        if (start.startsWith("data:") && start.contains(";base64,")) {
            String type = start.substring(5, start.indexOf(";base64,"));
            return type.substring(type.indexOf(StrUtil.SLASH) + 1);
        }
        return "";
    }

    /**
     * 根据文件后缀获得contentType
     *
     * @param fileType 文件后缀  .jpg
     * @return contentType
     */
    public static String getContentType(String fileType) {
        if (!fileType.startsWith(StrUtil.DOT)) {
            fileType = StrUtil.DOT + fileType;
        }
        if (FileConstant.FileType.BMP.equalsIgnoreCase(fileType)) {
            return "image/bmp";
        }
        if (FileConstant.FileType.GIF.equalsIgnoreCase(fileType)) {
            return "image/gif";
        }
        if (FileConstant.FileType.JPEG.equalsIgnoreCase(fileType) ||
                FileConstant.FileType.JPG.equalsIgnoreCase(fileType)) {
            return "image/jpg";
        }
        if (FileConstant.FileType.PNG.equalsIgnoreCase(fileType)) {
            return "image/png";
        }
        if (FileConstant.FileType.HTML.equalsIgnoreCase(fileType)) {
            return "text/html";
        }
        if (FileConstant.FileType.TXT.equalsIgnoreCase(fileType)) {
            return "text/plain";
        }
        if (FileConstant.FileType.VSD.equalsIgnoreCase(fileType)) {
            return "application/vnd.visio";
        }
        if (FileConstant.FileType.PPT.equalsIgnoreCase(fileType) ||
                FileConstant.FileType.PPTX.equalsIgnoreCase(fileType)) {
            return "application/vnd.ms-powerpoint";
        }
        if (FileConstant.FileType.DOC.equalsIgnoreCase(fileType) ||
                FileConstant.FileType.DOCX.equalsIgnoreCase(fileType)) {
            return "application/msword";
        }
        if (FileConstant.FileType.XML.equalsIgnoreCase(fileType)) {
            return "text/xml";
        }
        return "";
    }
}
