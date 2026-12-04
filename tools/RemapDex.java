import org.jf.dexlib2.DexFileFactory;
import org.jf.dexlib2.dexbacked.DexBackedDexFile;
import org.jf.dexlib2.iface.ClassDef;
import org.jf.dexlib2.iface.DexFile;
import org.jf.dexlib2.rewriter.DexRewriter;
import org.jf.dexlib2.rewriter.Rewriter;
import org.jf.dexlib2.rewriter.RewriterModule;
import org.jf.dexlib2.rewriter.Rewriters;
import org.jf.dexlib2.writer.pool.DexPool;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * 用 dexlib2 把「上游 remap 插件」在构建期做的类型重映射补回来。
 *
 * 上游 gkd-hidden-api 里的 *Hidden 类都带 @RemapType(真实类)，
 * remap 插件会把字节码里的引用改写成真实框架类；那个插件要求 JVM 21，
 * 本机跑不起来，所以这里在成品 dex 上做同一件事：改类型描述符。
 */
public class RemapDex {
    public static void main(String[] args) throws Exception {
        File in = new File(args[0]);
        File out = new File(args[1]);
        final Map<String, String> map = new HashMap<>();

        map.put("Landroid/accessibilityservice/AccessibilityServiceInfoHidden;", "Landroid/accessibilityservice/AccessibilityServiceInfo;");
        map.put("Landroid/app/AppOpsManagerHidden;", "Landroid/app/AppOpsManager;");
        map.put("Landroid/app/TaskInfoHidden;", "Landroid/app/TaskInfo;");
        map.put("Landroid/app/UiAutomationHidden;", "Landroid/app/UiAutomation;");
        map.put("Landroid/content/IntentSenderHidden;", "Landroid/content/IntentSender;");
        map.put("Landroid/content/pm/PackageInfoHidden;", "Landroid/content/pm/PackageInfo;");
        map.put("Landroid/content/pm/PackageInstallerSessionHidden;", "Landroid/content/pm/PackageInstaller$Session;");
        map.put("Landroid/content/pm/PackageInstallerSessionParamsHidden;", "Landroid/content/pm/PackageInstaller$SessionParams;");
        map.put("Landroid/content/pm/PackageManagerHidden;", "Landroid/content/pm/PackageManager;");
        map.put("Landroid/os/UserManagerHidden;", "Landroid/os/UserManager;");
        map.put("Landroid/view/SurfaceControlHidden;", "Landroid/view/SurfaceControl;");
        map.put("Landroid/view/accessibility/AccessibilityNodeInfoHidden;", "Landroid/view/accessibility/AccessibilityNodeInfo;");
        map.put("Landroid/view/KeyEventHidden;", "Landroid/view/KeyEvent;");
        map.put("Landroid/view/MotionEventHidden;", "Landroid/view/MotionEvent;");
        map.put("Landroid/hardware/input/InputManagerHidden;", "Landroid/hardware/input/InputManager;");
        for (int i = 2; i < args.length; i++) {
            String[] p = args[i].split("->");
            map.put(p[0], p[1]);
        }
        DexBackedDexFile dex = DexFileFactory.loadDexFile(in, null);
        RewriterModule module = new RewriterModule() {
            @Override
            public Rewriter<String> getTypeRewriter(Rewriters rw) {
                final Rewriter<String> def = super.getTypeRewriter(rw);
                return new Rewriter<String>() {
                    @Override
                    public String rewrite(String value) {
                        String hit = map.get(value);
                        return hit != null ? hit : def.rewrite(value);
                    }
                };
            }
        };
        DexFile rewritten = new DexRewriter(module).getDexFileRewriter().rewrite(dex);
        int n = 0;
        for (ClassDef c : rewritten.getClasses()) n++;
        DexPool.writeTo(out.getAbsolutePath(), rewritten);
        System.out.println("rewrote " + in.getName() + " -> " + out.getName() + " classes=" + n + " bytes=" + out.length());
    }
}
