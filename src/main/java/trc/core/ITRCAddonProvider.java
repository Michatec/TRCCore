package trc.core;

public interface ITRCAddonProvider {
    String entrypoint();
    String id();
    String version();
    ITRCAddon create();
}
