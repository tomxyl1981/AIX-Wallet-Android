package com.aixwallet.model;

public class ServerStats {
    private String aixStatus;
    private String networkStatus;
    private String blockHeight;
    private String totalSupply;

    public ServerStats(String aixStatus, String networkStatus, String blockHeight, String totalSupply) {
        this.aixStatus = aixStatus;
        this.networkStatus = networkStatus;
        this.blockHeight = blockHeight;
        this.totalSupply = totalSupply;
    }

    public String getAixStatus() {
        return aixStatus;
    }

    public void setAixStatus(String aixStatus) {
        this.aixStatus = aixStatus;
    }

    public String getNetworkStatus() {
        return networkStatus;
    }

    public void setNetworkStatus(String networkStatus) {
        this.networkStatus = networkStatus;
    }

    public String getBlockHeight() {
        return blockHeight;
    }

    public void setBlockHeight(String blockHeight) {
        this.blockHeight = blockHeight;
    }

    public String getTotalSupply() {
        return totalSupply;
    }

    public void setTotalSupply(String totalSupply) {
        this.totalSupply = totalSupply;
    }
}