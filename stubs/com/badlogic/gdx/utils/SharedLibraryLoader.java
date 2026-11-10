package com.badlogic.gdx.utils;
// stand-in for gdx-jnigen-loader (a separate tiny library that Maven supplies); only for compiling here
public class SharedLibraryLoader {
  public static Os os = Os.Linux; public static boolean isWindows = false, isLinux = true, isMac = false, isIos = false, isAndroid = false, isARM = false, is64Bit = true;
  public static String abi = "";
  public SharedLibraryLoader() {} public SharedLibraryLoader(String f) {}
  public void load(String name) {}
  public static synchronized void load() {}
  public static void setLoaded(String n) {}
}
