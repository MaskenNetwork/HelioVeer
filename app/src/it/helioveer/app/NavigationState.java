package it.helioveer.app;

/** Navigation hierarchy shared by the toolbar and the system Back action. */
final class NavigationState {
    String page="home", setupOrigin="home";
    int step;

    boolean setup(){return page.equals("intro");}
    boolean section(){return page.startsWith("section:");}
    String sectionName(){return section()?page.substring(8):"";}
    boolean showsMenu(){return !setup();}
    boolean showsBack(){return setup()&&(step>0||!setupOrigin.equals("home"));}

    boolean select(String destination){
        if(!validDestination(destination))throw new IllegalArgumentException("Unknown destination");
        if(page.equals(destination))return false;
        page=destination;return true;
    }
    void startSetup(){setupOrigin=setup()?setupOrigin:page;step=0;page="intro";}
    void finishSetup(){page=validDestination(setupOrigin)?setupOrigin:"home";step=0;}
    boolean back(){
        if(setup()){
            if(step>0)step--;else finishSetup();
            return true;
        }
        return !page.equals("home")&&select("home");
    }
    void restore(String savedPage,int savedStep,String origin){
        page="intro".equals(savedPage)?"intro":validDestination(savedPage)?savedPage:"home";
        step=Math.max(0,Math.min(2,savedStep));
        setupOrigin=validDestination(origin)?origin:"home";
    }
    private static boolean validDestination(String value){
        return "home".equals(value)||"section:appearance".equals(value)
            ||"section:configuration".equals(value)||"section:catalog".equals(value)
            ||"section:guide".equals(value)||"section:about".equals(value);
    }
}
