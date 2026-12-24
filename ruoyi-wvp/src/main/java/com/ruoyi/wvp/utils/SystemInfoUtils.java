package com.ruoyi.wvp.utils;

import lombok.extern.slf4j.Slf4j;
import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.GlobalMemory;
import oshi.hardware.HardwareAbstractionLayer;
import oshi.hardware.NetworkIF;
import oshi.software.os.OperatingSystem;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 实现参考自xiaozhangnomoney原创文章，
 * 版权声明：本文为xiaozhangnomoney原创文章，遵循 CC 4.0 BY-SA 版权协议，转载请附上原文出处链接和本声明
 * 原文出处链接：https://blog.csdn.net/xiaozhangnomoney/article/details/107769147
 */
@Slf4j
public class SystemInfoUtils {

    private static final SystemInfo SYSTEM_INFO = new SystemInfo();
    private static final HardwareAbstractionLayer HARDWARE = SYSTEM_INFO.getHardware();
    private static final long NETWORK_IF_CACHE_TTL_NANOS = TimeUnit.MINUTES.toNanos(5);

    private static long[] lastCpuTicks;
    private static NetworkIF cachedNetworkIf;
    private static long cachedNetworkIfAtNanos;
    private static long lastNetRecv;
    private static long lastNetSent;
    private static long lastNetSampleNanos;

    private static NetworkIF getCachedNetworkIf(long nowNanos) {
        boolean expired = cachedNetworkIf == null
                || (nowNanos - cachedNetworkIfAtNanos) >= NETWORK_IF_CACHE_TTL_NANOS;
        if (!expired) {
            if (cachedNetworkIf.updateAttributes()) {
                return cachedNetworkIf;
            }
        }
        List<NetworkIF> networkIFs = HARDWARE.getNetworkIFs();
        if (networkIFs == null || networkIFs.isEmpty()) {
            cachedNetworkIf = null;
            cachedNetworkIfAtNanos = 0L;
            lastNetSampleNanos = 0L;
            return null;
        }
        cachedNetworkIf = networkIFs.get(networkIFs.size() - 1);
        cachedNetworkIfAtNanos = nowNanos;
        cachedNetworkIf.updateAttributes();
        return cachedNetworkIf;
    }

    /**
     * 获取cpu信息
     * @return
     * @throws InterruptedException
     */
    public static synchronized double getCpuInfo() throws InterruptedException {
        CentralProcessor processor = HARDWARE.getProcessor();
        long[] ticks = processor.getSystemCpuLoadTicks();
        if (lastCpuTicks == null) {
            lastCpuTicks = ticks;
            return 0.0;
        }
        double load = processor.getSystemCpuLoadBetweenTicks(lastCpuTicks);
        lastCpuTicks = ticks;
        return Double.isNaN(load) || load < 0 ? 0.0 : load;
    }

    /**
     * 获取内存使用率
     * @return
     */
    public static double getMemInfo(){
        GlobalMemory memory = HARDWARE.getMemory();
        //总内存
        long totalByte = memory.getTotal();
        //剩余
        long acaliableByte = memory.getAvailable();
        return (totalByte-acaliableByte)*1.0/totalByte;
    }

    /**
     * 获取网络上传和下载
     * @return
     */
    public static synchronized Map<String,Double> getNetworkInterfaces() {
        HashMap<String, Double> map = new HashMap<>();
        long nowNanos = System.nanoTime();
        NetworkIF networkIF = getCachedNetworkIf(nowNanos);
        if (networkIF == null) {
            map.put("in", 0.0);
            map.put("out", 0.0);
            return map;
        }
        long curRecv = networkIF.getBytesRecv();
        long curSent = networkIF.getBytesSent();
        if (lastNetSampleNanos == 0L) {
            lastNetRecv = curRecv;
            lastNetSent = curSent;
            lastNetSampleNanos = nowNanos;
            map.put("in", 0.0);
            map.put("out", 0.0);
            return map;
        }
        double elapsedSec = Math.max((nowNanos - lastNetSampleNanos) / 1_000_000_000.0, 1e-3);
        // 速度单位: Mbps
        map.put("in", formatUnits(Math.max(0L, curRecv - lastNetRecv), 1048576L) / elapsedSec);
        map.put("out", formatUnits(Math.max(0L, curSent - lastNetSent), 1048576L) / elapsedSec);
        lastNetRecv = curRecv;
        lastNetSent = curSent;
        lastNetSampleNanos = nowNanos;
        return map;
    }

    /**
     * 获取带宽总值
     * @return
     */
    public static synchronized long getNetworkTotal() {
        NetworkIF networkIF = getCachedNetworkIf(System.nanoTime());
        if (networkIF == null) {
            return 0L;
        }
        return networkIF.getSpeed()/1048576L/8L;
    }

    public static double formatUnits(long value, long prefix) {
        return (double)value / (double)prefix;
    }

    /**
     * 获取进程数
     * @return
     */
    public static int getProcessesCount(){
        OperatingSystem os = SYSTEM_INFO.getOperatingSystem();

        int processCount = os.getProcessCount();
        return processCount;
    }

    public static List<Map<String, Object>> getDiskInfo() {
        List<Map<String, Object>> result = new ArrayList<>();

        String osName = System.getProperty("os.name");
        List<String> pathArray = new ArrayList<>();
        if (osName.startsWith("Mac OS")) {
            // 苹果
            pathArray.add("/");
        } else if (osName.startsWith("Windows")) {
            // windows
            pathArray.add("C:");
        } else {
            pathArray.add("/");
            pathArray.add("/home");
        }
        for (String path : pathArray) {
            Map<String, Object> infoMap = new HashMap<>();
            infoMap.put("path", path);
            File partitionFile = new File(path);
            // 单位： GB
            infoMap.put("use", (partitionFile.getTotalSpace() - partitionFile.getFreeSpace())/1024/1024/1024D);
            infoMap.put("free", partitionFile.getFreeSpace()/1024/1024/1024D);
            result.add(infoMap);
        }
        return result;
    }
}
