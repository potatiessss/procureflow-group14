package com.procureflow.osgi;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.launch.Framework;
import org.osgi.framework.launch.FrameworkFactory;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;

/**
 * Plain Java entry point that embeds Apache Felix instead of running it as a
 * standalone process. It installs every jar in the bundles/ directory
 * (Felix SCR, Gogo shell, base-library, vendor-component) and starts them,
 * then blocks so the Gogo shell can take over the terminal - type "lb" to
 * list bundles or "scr:list" to see the registered VendorService.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) throws Exception {
        File bundlesDir = new File(args.length > 0 ? args[0] : "bundles");
        File[] jars = bundlesDir.listFiles((dir, name) -> name.endsWith(".jar"));
        if (jars == null || jars.length == 0) {
            throw new IllegalStateException("No bundle jars found in " + bundlesDir.getAbsolutePath()
                    + " - run 'mvn package' first so maven-dependency-plugin can populate it.");
        }

        Map<String, String> config = new HashMap<>();
        config.put("org.osgi.framework.storage.clean", "onFirstInit");
        config.put("felix.auto.deploy.action", "none");

        FrameworkFactory frameworkFactory = ServiceLoader.load(FrameworkFactory.class).iterator().next();
        Framework framework = frameworkFactory.newFramework(config);
        framework.init();

        BundleContext context = framework.getBundleContext();
        List<Bundle> installed = new ArrayList<>();
        for (File jar : jars) {
            installed.add(context.installBundle(jar.toURI().toString()));
        }

        framework.start();
        for (Bundle bundle : installed) {
            bundle.start();
        }

        System.out.println("ProcureFlow OSGi runtime started. Installed bundles:");
        for (Bundle bundle : context.getBundles()) {
            String state = bundle.getState() == Bundle.ACTIVE ? "ACTIVE" : "state=" + bundle.getState();
            System.out.printf("  [%d] %-45s %s%n", bundle.getBundleId(), bundle.getSymbolicName(), state);
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                framework.stop();
                framework.waitForStop(5000);
            } catch (Exception ignored) {
                // best-effort shutdown
            }
        }));

        framework.waitForStop(0);
    }
}
