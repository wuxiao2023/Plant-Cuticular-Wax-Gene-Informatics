package cn.kite3.plantproject.utils;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.List;

public class TerminalUtils {

    /**
     * 运行指令
     * @param command
     * @return
     */
    public static int runCommand(List<String> command){
        try{
            // Start the Blast+ command
            ProcessBuilder pb = new ProcessBuilder(command);
            Process process = pb.start();

            // Print the output of the Blast+ command
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                LogUtils.debugLog(line);
            }

            // Wait for the Blast+ command to finish
            int exitCode = process.waitFor();
            LogUtils.debugLog("Blast+ command exited with code " + exitCode);
            return exitCode;

        }catch (Exception e){
            LogUtils.debugLog("Blast+ command exited with error " + e.toString());
        }

        return 0;
    }

}
