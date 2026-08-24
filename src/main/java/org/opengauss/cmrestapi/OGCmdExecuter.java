/*
 * Copyright (c) 2021 Huawei Technologies Co.,Ltd.
 *
 * CM is licensed under Mulan PSL v2.
 * You can use this software according to the terms and conditions of the Mulan PSL v2.
 * You may obtain a copy of Mulan PSL v2 at:
 *
 *          http://license.coscl.org.cn/MulanPSL2
 *
 * THIS SOFTWARE IS PROVIDED ON AN "AS IS" BASIS, WITHOUT WARRANTIES OF ANY KIND,
 * EITHER EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO NON-INFRINGEMENT,
 * MERCHANTABILITY OR FIT FOR A PARTICULAR PURPOSE.
 * See the Mulan PSL v2 for more details.
 */
package org.opengauss.cmrestapi;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @Title: OGCmdExecuter
 * @author: xuemengen
 * @Description: 
 * openGauss command executer.
 * Created on: 2022/09/08
 */
public class OGCmdExecuter {
    private final String envFile;
    private final String SOURCE_ENV_CMD;
    private static final String EXEC_WITH_ENV_SCRIPT =
            "readonly _CMRESTAPI_ENV_FILE=\"$1\"; shift; "
            + "readonly -a _CMRESTAPI_COMMAND=(\"$@\"); set --; "
            + "source \"$_CMRESTAPI_ENV_FILE\"; \"${_CMRESTAPI_COMMAND[@]}\"";
    private static final String READ_ENV_VARIABLE_SCRIPT =
            "readonly _CMRESTAPI_ENV_FILE=\"$1\"; "
            + "readonly _CMRESTAPI_ENV_NAME=\"$2\"; shift 2; set --; "
            + "source \"$_CMRESTAPI_ENV_FILE\"; printf '%s\\n' \"${!_CMRESTAPI_ENV_NAME}\"";
    private static Logger logger = LoggerFactory.getLogger(OGCmdExecuter.class);

    public OGCmdExecuter(String envFile) {
        this.envFile = Paths.get(envFile).toAbsolutePath().toString();
        this.SOURCE_ENV_CMD = "source " + quoteShellArgument(this.envFile) + "; ";
    }

    /**
     * @Title: CmdResult
     * @author: xuemengen
     * @Description: Result of executing command.
     * Created on: 2022/09/08
     */
    static class CmdResult {
        int statusCode;
        String resultString;
        public CmdResult(int s, String res) {
            statusCode = s;
            resultString = res;
        }
    }

    /**
     * @Title: execCmd
     * @Description:
     * Execute shell command
     * @param command
     * @return
     * CmdResult
     */
    public static CmdResult execCmd(String command) {
        return execCmd(new String[]{"/bin/sh", "-c", command});
    }

    private static CmdResult execCmd(String[] command) {
        logger.debug("Executing command: {}.", command[0]);
        Process process = null;
        try {
            process = Runtime.getRuntime().exec(command);
        } catch (IOException e) {
            logger.error("Exception happened when executing command: {}.", command[0], e);
            return null;
        }
        try (BufferedReader br = new BufferedReader(
            new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuffer sb = new StringBuffer();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append(System.lineSeparator());
            }
            int statusCode = process.waitFor();
            String resultString = sb.toString();
            logger.debug("Result:\nstatusCode: {}\nresultString: {}", statusCode, resultString);
            return new CmdResult(statusCode, resultString);
        } catch (IOException | InterruptedException exp) {
            if (exp instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            logger.error("Exception happened when executing command: {}.", command[0], exp);
        }
        return null;
    }

    /**
     * Loads the trusted CM environment and executes the supplied argv without
     * interpolating any argument into shell source.
     */
    public static CmdResult execCommandWithEnv(String envFile, String... arguments) {
        if (envFile == null || arguments == null || arguments.length == 0) {
            return new CmdResult(-1, "Environment file and command are required");
        }
        List<String> command = new ArrayList<>();
        command.add("/bin/bash");
        command.add("-c");
        command.add(EXEC_WITH_ENV_SCRIPT);
        command.add("cmrestapi");
        command.add(Paths.get(envFile).toAbsolutePath().toString());
        for (String argument : arguments) {
            command.add(argument);
        }
        return execCmd(command.toArray(new String[0]));
    }

    /**
     * Reads a variable set by the trusted environment file, including variables
     * which are not exported by that file.
     */
    public static CmdResult readEnvironmentVariable(String envFile, String variableName) {
        if (envFile == null || variableName == null
                || !variableName.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            return new CmdResult(-1, "Environment file and variable name are required");
        }
        return execCmd(new String[]{"/bin/bash", "-c", READ_ENV_VARIABLE_SCRIPT,
                "cmrestapi", Paths.get(envFile).toAbsolutePath().toString(), variableName});
    }

    private CmdResult execWithEnv(String... arguments) {
        return execCommandWithEnv(envFile, arguments);
    }

    private static String quoteShellArgument(String value) {
        return "'" + value.replace("'", "'\"'\"'") + "'";
    }
    
    private String getCmctlCmd(String action, String options) {
        return "cm_ctl " + action + " " + options;
    }

    private String getGrcmdCmd(String action, String options) {
        return "grcmd " + action + " " + options;
    }

    /**
     * @Title: gsctlQuery
     * @Description:
     * Execute gs_ctl query -D DATAPATH.
     * @return
     * CmdResult
     */
    public CmdResult gsctlQuery() {
        String cmd = SOURCE_ENV_CMD + "timeout 5 "
                + "gs_ctl query -D " + CMRestAPI.dataPath;
        return execCmd(cmd);
    }

    /**
     * @Title: cmctlQuery
     * @Description:
     * cm_ctl query 
     * @return
     * CmdResult
     */
    public CmdResult cmctlQuery() {
        String cmd = SOURCE_ENV_CMD + getCmctlCmd("query", " -Cvipdw");
        return execCmd(cmd);
    }
    
    /**
     * @Title: cmctlQuery
     * @Description:
     * cm_ctl query with options
     * @param options
     * @return
     * CmdResult
     */
    public CmdResult cmctlQuery(String options) {
        String cmd = SOURCE_ENV_CMD + getCmctlCmd("query", options);
        return execCmd(cmd);
    }
    
    /**
     * @Title: cmctlViewNode
     * @Description:
     * Execute cm_ctl view -n nodeId
     * @param nodeId
     * @return
     * CmdResult
     */
    public CmdResult cmctlViewNode(String nodeId) {
        String options = "";
        if (nodeId == null || !"".equals(nodeId) ) {
            options = "-n " + nodeId;
        }
        String cmd = SOURCE_ENV_CMD + "timeout 5 " + getCmctlCmd("view", options);
        return execCmd(cmd);
    }
    
    /**
     * @Title: cmctlViewAll
     * @Description:
     * Execute cm_ctl view -n nodeId
     * @param nodeId
     * @return
     * CmdResult
     */
    public CmdResult cmctlViewAll() {
        String cmd = SOURCE_ENV_CMD + "timeout 5 " + getCmctlCmd("view", null);
        return execCmd(cmd);
    }
    
    /**
     * @Title: cmctlViewNative
     * @Description:
     * Execute cm_ctl view -N. Get static config info of current node.
     * @return
     * CmdResult
     */
    public CmdResult cmctlViewNative() {
        String cmd = SOURCE_ENV_CMD + "timeout 5 " + getCmctlCmd("view", "-N");
        return execCmd(cmd);
    }

    /**
     * @Title: cmctlDdb
     * @Description:
     * cm_ctl ddb DCC_CMD
     * DCC_CMD:
     *     [--prefix] --get key
     *     --put key value
     *  [--prefix] --delete key
     *  --cluster_info
     *  --leader_info
     * @param action
     * @param hasPrefix
     * @param key
     * @param value
     * @return
     * CmdResult
     */
    private CmdResult cmctlDdb(String action, boolean hasPrefix, String key, String value) {
        List<String> command = new ArrayList<>();
        command.add("cm_ctl");
        command.add("ddb");
        if (hasPrefix) {
            command.add("--prefix");
        }
        command.add(action);
        if (!"--cluster_info".equals(action) && !"--leader_info".equals(action)) {
            command.add(key);
            if ("--put".equals(action)) {
                command.add(value);
            }
        }
        return execWithEnv(command.toArray(new String[0]));
    }

    /**
     * @Title: cmctlDdbPut
     * @Description:
     * cm_ctl ddb --put key value
     * @param key
     * @param value
     * @return
     * CmdResult
     */
    public CmdResult cmctlDdbPut(String key, String value) {
        return cmctlDdb("--put", false, key, value);
    }

    // reload cm config
    public CmdResult reloadCmConfig(String mode) {
        if ("agent".equals(mode)) {
            return reloadCmAgentConfig();
        } else if ("server".equals(mode)) {
            return reloadCmServerConfig();
        }
        return new CmdResult(-1, "invalid mode");
    }

    // reload cm agent config
    public CmdResult reloadCmAgentConfig() {
        String cmd = SOURCE_ENV_CMD + getCmctlCmd("reload ", " --param --agent");
        return execCmd(cmd);
    }

    // reload cm server config
    public CmdResult reloadCmServerConfig() {
        String cmd = SOURCE_ENV_CMD + getCmctlCmd("reload ", " --param --server");
        return execCmd(cmd);
    }

    // set cm config
    public CmdResult setCmConfig(String mode, String key, String value) {
        if ("agent".equals(mode)) {
            return setCmAgentConfig(key, value);
        } else if ("server".equals(mode)) {
            return setCmServerConfig(key, value);
        }
        return new CmdResult(-1, "invalid mode");
    }

    // set cm agent config
    public CmdResult setCmAgentConfig(String key, String value) {
        String trimmedKey = (key != null) ? key.trim() : "";
        String trimmedValue = (value != null) ? value.trim() : "";
        return execWithEnv("cm_ctl", "set", "--param", "--agent", "-k",
                trimmedKey + "=" + trimmedValue);
    }

    // set cm server config
    public CmdResult setCmServerConfig(String key, String value) {
        String trimmedKey = (key != null) ? key.trim() : "";
        String trimmedValue = (value != null) ? value.trim() : "";
        return execWithEnv("cm_ctl", "set", "--param", "--server", "-k",
                trimmedKey + "=" + trimmedValue);
    }

    // get cm config
    public CmdResult getCmConfig(String mode, String key) {
        if ("agent".equals(mode)) {
            return getCmAgentConfig(key);
        } else if ("server".equals(mode)) {
            return getCmServerConfig(key);
        }
        return new CmdResult(-1, "invalid mode");
    }

    // get cm agent config
    public CmdResult getCmAgentConfig(String key) {
        // cm_ctl list --param --agent | grep key
        String cmd = SOURCE_ENV_CMD + getCmctlCmd("list --param --agent | grep " + key, "");
        return execCmd(cmd);
    }

    // get cm server config
    public CmdResult getCmServerConfig(String key) {
        // cm_ctl list --param --server | grep key
        String cmd = SOURCE_ENV_CMD + getCmctlCmd("list --param --server | grep " + key, "");
        return execCmd(cmd);
    }

    // set gr config
    public CmdResult setGrConfig(String key, String value) {
        return execWithEnv("grcmd", "setcfg", "-n", key, "-v", value, "-s", "both");
    }

    // get gr config
    public CmdResult getGrConfig(String key) {
        String cmd = SOURCE_ENV_CMD + getGrcmdCmd("getcfg ", "-n " + key);
        return execCmd(cmd);
    }

    // stop cluster
    public CmdResult stopCluster() {
        String cmd = SOURCE_ENV_CMD + getCmctlCmd("stop", "");
        return execCmd(cmd);
    }

    // stop node
    public CmdResult stopNode(String nodeId) {
        String cmd = SOURCE_ENV_CMD + getCmctlCmd("stop -n ", nodeId);
        return execCmd(cmd);
    }

    // start cluster
    public CmdResult startCluster() {
        String cmd = SOURCE_ENV_CMD + getCmctlCmd("start", "");
        return execCmd(cmd);
    }

    // start node
    public CmdResult startNode(String nodeId) {
        String cmd = SOURCE_ENV_CMD + getCmctlCmd("start -n ", nodeId);
        return execCmd(cmd);
    }

    // switchover
    public CmdResult cmctlSwitchover(String nodeId) {
        String option;
        if (CMRestAPI.isOGRecorder) {
            option = "";
        } else {
            option = " -D $PGDATA";
        }
        String cmd = SOURCE_ENV_CMD + getCmctlCmd("switchover -n ", nodeId) + option;
        return execCmd(cmd);
    }

    // switchover node
    public CmdResult switchover(String nodeId) {
        return cmctlSwitchover(nodeId);
    }

    // get gr data usage result
    public CmdResult grcmdDataUsage() {
        String cmd = SOURCE_ENV_CMD + getGrcmdCmd("datausage", "");
        return execCmd(cmd);
    }

    // get gr data usage
    public CmdResult datausage() {
        return grcmdDataUsage();
    }

    // get gr status
    public CmdResult getstatus() {
        String cmd = SOURCE_ENV_CMD + getGrcmdCmd("getstatus", "");
        return execCmd(cmd);
    }

    // get gr performance
    public CmdResult performance() {
        String cmd = SOURCE_ENV_CMD + getGrcmdCmd("ts", "");
        return execCmd(cmd);
    }
    /**
     * @Title: cmctlDdbGet
     * @Description:
     * cm_ctl ddb [--prefix] --get
     * @param key
     * @param hasPrefix
     * @return
     * CmdResult
     */
    private CmdResult cmctlDdbGet(String key, Boolean hasPrefix) {
        return cmctlDdb("--get", hasPrefix, key, null);
    }

    /**
     * @Title: cmctlDdbGet
     * @Description:
     * cm_ctl ddb --get
     * @param key
     * @return
     * CmdResult
     */
    public CmdResult cmctlDdbGet(String key) {
        return cmctlDdbGet(key, false);
    }

    /**
     * @Title: cmctlDdbGetPrefix
     * @Description:
     * cm_ctl ddb --prefix --get
     * @param key
     * @return
     * CmdResult
     */
    public CmdResult cmctlDdbGetPrefix(String key) {
        return cmctlDdbGet(key, true);
    }

    /**
     * @Title: cmctlDdbDelete
     * @Description:
     * cm_ctl ddb --delete
     * @param key
     * @return
     * CmdResult
     */
    public CmdResult cmctlDdbDelete(String key) {
        return cmctlDdb("--delete", false, key, null);
    }

    /**
     * @Title: cmctlDdbDeletePrefix
     * @Description:
     * cm_ctl ddb --prefix --delete
     * @param key
     * @return
     * CmdResult
     */
    public CmdResult cmctlDdbDeletePrefix(String key) {
        return cmctlDdb("--delete", true, key, null);
    }
    
    /**
     * @Title: deleteRecvAddr
     * @Description:
     * Delete receive address
     * @param clientIp
     * @param app
     * @return
     * CmdResult
     */
    public CmdResult deleteRecvAddr(String clientIp, String app) {
        String key = CMRestAPI.PREFIX + clientIp;
        if (app == null || "".equals(app)) {
            return cmctlDdbDeletePrefix(key);
        }
        key += "/" + app;
        return cmctlDdbDelete(key);
    }
    
    /**
     * @Title: getRecvAddrList
     * @Description:
     * Get receive address list from dcc.
     * @return
     * Map<String,String>: [.., {"clientIp/app", recvAddr}, ..]
     */
    public Map<String, String> getRecvAddrList() {
        CmdResult cmdResult = cmctlDdbGetPrefix(CMRestAPI.PREFIX);
        if (cmdResult.statusCode != 0 || cmdResult.resultString.matches("Key not found")) {
            return null;
        }
        Map<String, String> clientIpRecvAddrMap = new HashMap<>();
        Pattern pattern = Pattern.compile(CMRestAPI.PREFIX + "(.*[\\s]+.*)[\\s]+?");
        Matcher matcher = pattern.matcher(cmdResult.resultString);
        while (matcher.find()) {
            String keyValue = matcher.group(1);
            String[] kv = keyValue.split("\\s+");
            clientIpRecvAddrMap.put(kv[0], kv[1]);
        }
        return clientIpRecvAddrMap;
    }

    /**
     * @Title: saveRecvAddr
     * @Description:
     * Save recvaddr to ddb
     * @param clientIp
     * @param app
     * @param recvAddr
     * @return
     * CmdResult
     */
    public CmdResult saveRecvAddr(String clientIp, String app, String recvAddr) {
        String key = CMRestAPI.PREFIX + clientIp;
        if (app != null && !"".equals(app)) {
            key += "/" + app;
        }
        return cmctlDdbPut(key, recvAddr);
    }

    /**
     * @Title: getClusterStatus
     * @Description:
     * Get cluster status by executing cm_ctl query -v.
     * @return
     * CmdResult
     */
    public CmdResult getClusterStatus() {
        return cmctlQuery("-v");
    }
    
    /**
     * @Title: getNodeStatus
     * @Description:
     * Get node status by executing cm_ctl query -v -i nodeId.
     * @param nodeId
     * @return
     * CmdResult
     */
    public CmdResult getNodeStatus(int nodeId) {
        return cmctlQuery("-v -n " + nodeId);
    }
}
