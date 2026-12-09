import cp.draw.*; import java.util.*; import java.io.*;
/** AtlasDump out.tsv : every registered picture that is a plain file: key, file, w, h, wrap (the input of tools/pack_atlas.py) */
public class AtlasDump { public static void main(String[] a) throws Exception { Art.load("res/art"); try (PrintWriter w = new PrintWriter(a[0])) { ArrayList<Art.Tex> l = new ArrayList<>(Art.TEX.values()); l.sort(Comparator.comparing(t -> t.key));
  for (Art.Tex t : l) if (t.file != null && t.png == null && !t.key.startsWith("atlas:")) w.println(t.key + "\t" + t.file + "\t" + t.w + "\t" + t.h + "\t" + t.wrap); } System.out.println("dumped"); } }
