package com.jubensha.store.common.file;

/**
 * 图片类型嗅探：只看文件头魔数，不信任扩展名与 Content-Type。
 *
 * <p>故意不支持 SVG —— SVG 可以内嵌脚本，作为用户上传的头像会引入 XSS 风险。</p>
 */
public final class ImageTypeDetector {

    private ImageTypeDetector() {
    }

    /**
     * @return jpg / png / gif / webp；无法识别时返回 null
     */
    public static String detect(byte[] data) {
        if (data == null || data.length < 12) {
            return null;
        }
        // JPEG: FF D8 FF
        if ((data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if ((data[0] & 0xFF) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G') {
            return "png";
        }
        // GIF: GIF8
        if (data[0] == 'G' && data[1] == 'I' && data[2] == 'F' && data[3] == '8') {
            return "gif";
        }
        // WEBP: RIFF....WEBP
        if (data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'
                && data[8] == 'W' && data[9] == 'E' && data[10] == 'B' && data[11] == 'P') {
            return "webp";
        }
        return null;
    }
}
