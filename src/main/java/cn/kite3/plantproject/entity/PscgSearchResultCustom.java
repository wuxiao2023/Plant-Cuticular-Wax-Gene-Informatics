package cn.kite3.plantproject.entity;

public class PscgSearchResultCustom {

    private Long id;
    private Long pscgSearchId;
    private String protein;
    private String arabidopsis;
    private String blastIdentity;
    private String blastEvalue;
    private String blastMinEvalue;
    private String blastMaxEvalue;
    private String blastBitScore;
    private String hmmPfamAccession;
    private String hmmEvalue;
    private String hmmMinEvalue;
    private String hmmMaxEvalue;
    private String hmmScore;
    private String arabidopsisShortName;


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPscgSearchId() {
        return pscgSearchId;
    }

    public void setPscgSearchId(Long pscgSearchId) {
        this.pscgSearchId = pscgSearchId;
    }

    public String getProtein() {
        return protein;
    }

    public void setProtein(String protein) {
        this.protein = protein;
    }

    public String getArabidopsis() {
        return arabidopsis;
    }

    public void setArabidopsis(String arabidopsis) {
        this.arabidopsis = arabidopsis;
    }

    public String getBlastIdentity() {
        return blastIdentity;
    }

    public void setBlastIdentity(String blastIdentity) {
        this.blastIdentity = blastIdentity;
    }

    public String getBlastEvalue() {
        return blastEvalue;
    }

    public void setBlastEvalue(String blastEvalue) {
        this.blastEvalue = blastEvalue;
    }

    public String getBlastMinEvalue() {
        return blastMinEvalue;
    }

    public void setBlastMinEvalue(String blastMinEvalue) {
        this.blastMinEvalue = blastMinEvalue;
    }

    public String getBlastMaxEvalue() {
        return blastMaxEvalue;
    }

    public void setBlastMaxEvalue(String blastMaxEvalue) {
        this.blastMaxEvalue = blastMaxEvalue;
    }

    public String getBlastBitScore() {
        return blastBitScore;
    }

    public void setBlastBitScore(String blastBitScore) {
        this.blastBitScore = blastBitScore;
    }

    public String getHmmPfamAccession() {
        return hmmPfamAccession;
    }

    public void setHmmPfamAccession(String hmmPfamAccession) {
        this.hmmPfamAccession = hmmPfamAccession;
    }

    public String getHmmEvalue() {
        return hmmEvalue;
    }

    public void setHmmEvalue(String hmmEvalue) {
        this.hmmEvalue = hmmEvalue;
    }

    public String getHmmMinEvalue() {
        return hmmMinEvalue;
    }

    public void setHmmMinEvalue(String hmmMinEvalue) {
        this.hmmMinEvalue = hmmMinEvalue;
    }

    public String getHmmMaxEvalue() {
        return hmmMaxEvalue;
    }

    public void setHmmMaxEvalue(String hmmMaxEvalue) {
        this.hmmMaxEvalue = hmmMaxEvalue;
    }

    public String getHmmScore() {
        return hmmScore;
    }

    public void setHmmScore(String hmmScore) {
        this.hmmScore = hmmScore;
    }

    public String getArabidopsisShortName() {
        return arabidopsisShortName;
    }

    public void setArabidopsisShortName(String arabidopsisShortName) {
        this.arabidopsisShortName = arabidopsisShortName;
    }

    @Override
    public String toString() {
        return "PscgSearchResultCustom{" +
        ", id=" + id +
        ", pscgSearchId=" + pscgSearchId +
        ", protein=" + protein +
        ", arabidopsis=" + arabidopsis +
        ", blastIdentity=" + blastIdentity +
        ", blastEvalue=" + blastEvalue +
        ", blastMinEvalue=" + blastMinEvalue +
        ", blastMaxEvalue=" + blastMaxEvalue +
        ", blastBitScore=" + blastBitScore +
        ", hmmPfamAccession=" + hmmPfamAccession +
        ", hmmEvalue=" + hmmEvalue +
        ", hmmMinEvalue=" + hmmMinEvalue +
        ", hmmMaxEvalue=" + hmmMaxEvalue +
        ", hmmScore=" + hmmScore +
        ", arabidopsisShortName=" + arabidopsisShortName +
        "}";
    }
}
