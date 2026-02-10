package com.aixwallet.model;

import java.io.Serializable;
import java.util.List;

public class Transaction implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private Status status;
    private String txid;
    private long timestamp;
    private long fee;
    private List<Input> inputs;
    private List<Output> outputs;

    public Transaction(Status status, String txid, long timestamp, long fee, List<Input> inputs, List<Output> outputs) {
        this.status = status;
        this.txid = txid;
        this.timestamp = timestamp;
        this.fee = fee;
        this.inputs = inputs;
        this.outputs = outputs;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public String getTxid() {
        return txid;
    }

    public void setTxid(String txid) {
        this.txid = txid;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public long getFee() {
        return fee;
    }

    public void setFee(long fee) {
        this.fee = fee;
    }

    public List<Input> getInputs() {
        return inputs;
    }

    public void setInputs(List<Input> inputs) {
        this.inputs = inputs;
    }

    public List<Output> getOutputs() {
        return outputs;
    }

    public void setOutputs(List<Output> outputs) {
        this.outputs = outputs;
    }

    public static class Status implements Serializable {
        private static final long serialVersionUID = 1L;
        
        private boolean confirmed;
        private int height;

        public Status(boolean confirmed, int height) {
            this.confirmed = confirmed;
            this.height = height;
        }

        public boolean isConfirmed() {
            return confirmed;
        }

        public void setConfirmed(boolean confirmed) {
            this.confirmed = confirmed;
        }

        public int getHeight() {
            return height;
        }

        public void setHeight(int height) {
            this.height = height;
        }
    }

    public static class Input implements Serializable {
        private static final long serialVersionUID = 1L;
        
        private String owner;
        private String coins;

        public Input(String owner, String coins) {
            this.owner = owner;
            this.coins = coins;
        }

        public String getOwner() {
            return owner;
        }

        public void setOwner(String owner) {
            this.owner = owner;
        }

        public String getCoins() {
            return coins;
        }

        public void setCoins(String coins) {
            this.coins = coins;
        }
    }

    public static class Output implements Serializable {
        private static final long serialVersionUID = 1L;
        
        private String dst;
        private String coins;

        public Output(String dst, String coins) {
            this.dst = dst;
            this.coins = coins;
        }

        public String getDst() {
            return dst;
        }

        public void setDst(String dst) {
            this.dst = dst;
        }

        public String getCoins() {
            return coins;
        }

        public void setCoins(String coins) {
            this.coins = coins;
        }
    }
}