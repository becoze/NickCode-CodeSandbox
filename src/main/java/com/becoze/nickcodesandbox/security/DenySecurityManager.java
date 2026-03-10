package com.becoze.nickcodesandbox.security;

import java.security.Permission;

public class DenySecurityManager extends SecurityManager {
    @Override
    public void checkPermission(Permission perm){
        throw new SecurityException("No permission " + perm.toString());
    }
}
