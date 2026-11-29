package com.jubensha.store.common.file;

/**
 * 文件存储抽象。
 *
 * <p>当前只有本地实现（{@link LocalFileStorage}）。接入对象存储时新增一个实现即可，
 * 上层（头像上传）不感知存储位置。</p>
 */
public interface FileStorage {

    /**
     * 保存文件并返回可公开访问的 URL。
     *
     * @param data     文件内容
     * @param bizDir   业务子目录，只允许白名单值（如 avatar）
     * @param ext      扩展名（不含点），由调用方根据魔数推断后传入
     * @return 形如 /api/v1/files/avatar/xxx.jpg 的地址
     */
    String store(byte[] data, String bizDir, String ext);

    /** 删除本系统托管的文件；外部链接 / preset 值会被忽略 */
    void deleteQuietly(String url);

    /** 判断 url 是否由本系统托管 */
    boolean isManaged(String url);
}
