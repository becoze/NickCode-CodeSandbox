package com.becoze.nickcodesandbox.security;

import java.security.Permission;

public class MySecurityManager extends SecurityManager {

    @Override
    public void checkPermission(Permission perm){
//        super.checkPermission(perm);
    }

    @Override
    public void checkExec(String cmd) {
        throw new SecurityException("No exec allowed: " + cmd);
    }

    @Override
    public void checkRead(String file) {
        throw new SecurityException("No read allowed: " + file);
    }

    @Override
    public void checkWrite(String file) {
        throw new SecurityException("No write allowed: " + file);
    }

    @Override
    public void checkDelete(String file) {
        throw new SecurityException("No delete allowed: " + file);
    }

    @Override
    public void checkConnect(String host, int port) {
        throw new SecurityException("No connect allowed: " + host + ":" + port);
    }

}
