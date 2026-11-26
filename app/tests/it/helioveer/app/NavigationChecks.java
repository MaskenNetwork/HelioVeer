package it.helioveer.app;

public final class NavigationChecks {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    public static void main(String[] args){
        NavigationState n=new NavigationState();
        check(!n.back(),"Back on home lets the activity handle unsaved changes and exit");
        for(String destination:new String[]{"home","section:appearance","section:configuration","section:catalog","section:guide","section:about"}){
            n.select(destination);
            check(n.showsMenu()&&!n.showsBack(),"All menu destinations have the same toolbar navigation: "+destination);
            check(!n.select(destination),"Selecting the current destination preserves its content");
            if(!destination.equals("home"))check(n.back()&&n.page.equals("home"),"Back from a primary section returns home");
        }
        n.startSetup();
        check(!n.showsMenu()&&!n.showsBack(),"First-run setup has no unrelated menu or back arrow");
        n.step=2;
        check(n.showsBack()&&n.back()&&n.step==1&&n.setup(),"Setup back goes to the previous step");
        check(n.back()&&n.step==0&&n.setup(),"Back from step two returns to step one");
        check(n.back()&&n.page.equals("home"),"Back at the first setup step returns home");
        n.select("section:guide");n.startSetup();
        check(n.showsBack(),"Setup opened from the guide can return immediately");
        n.step=2;n.finishSetup();
        check(n.page.equals("section:guide"),"Completing setup returns to its source");
        n.startSetup();n.step=1;
        NavigationState restored=new NavigationState();restored.restore(n.page,n.step,n.setupOrigin);
        check(restored.back()&&restored.step==0&&restored.showsBack(),"Recreation preserves the setup step and parent");
        check(restored.back()&&restored.page.equals("section:guide"),"Recreated setup returns to the guide");
        restored.restore("invalid",99,"invalid");
        check(restored.page.equals("home")&&restored.step==2,"Invalid saved navigation is bounded");
        restored.restore("section:language",0,"section:language");
        check(restored.page.equals("home")&&restored.setupOrigin.equals("home"),"Removed language page restores safely to home");
        System.out.println("PASS: "+checks+" navigation checks");
    }
}
