package university.config;

public final class ConfigValidatorCli {

    private ConfigValidatorCli() {
    }

    public static void main(String[] args) {
        ApplicationConfig config = ApplicationConfig.loadFromSystemOrEnv();
        System.out.println("Validated config for environment: " + config.getEnvironment());
    }
}