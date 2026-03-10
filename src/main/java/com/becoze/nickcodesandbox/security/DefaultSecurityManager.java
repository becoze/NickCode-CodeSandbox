package com.becoze.nickcodesandbox.security;

import java.security.Permission;

public class DefaultSecurityManager extends SecurityManager {
    @Override
    public void checkPermission(Permission perm){
        System.out.println("Allow all by default");
        System.out.println(perm);
    }
}
