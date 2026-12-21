package cn.kite3.plantproject.entity;

/**
 * <p>
 * 
 * </p>
 *
 * @author ${author}
 * @since 2023-03-05
 */
public class PscgSearchCustom {

    private Long id;
    private Long geneId;
    private Long plantId;
    private String blastEvalue;
    private String hmmEvalue;
    private Long blastOutId;
    private String hmmOutIds;


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getGeneId() {
        return geneId;
    }

    public void setGeneId(Long geneId) {
        this.geneId = geneId;
    }

    public Long getPlantId() {
        return plantId;
    }

    public void setPlantId(Long plantId) {
        this.plantId = plantId;
    }

    public String getBlastEvalue() {
        return blastEvalue;
    }

    public void setBlastEvalue(String blastEvalue) {
        this.blastEvalue = blastEvalue;
    }

    public String getHmmEvalue() {
        return hmmEvalue;
    }

    public void setHmmEvalue(String hmmEvalue) {
        this.hmmEvalue = hmmEvalue;
    }

    public Long getBlastOutId() {
        return blastOutId;
    }

    public void setBlastOutId(Long blastOutId) {
        this.blastOutId = blastOutId;
    }

    public String getHmmOutIds() {
        return hmmOutIds;
    }

    public void setHmmOutIds(String hmmOutIds) {
        this.hmmOutIds = hmmOutIds;
    }

    @Override
    public String toString() {
        return "PscgSearchCustom{" +
        ", id=" + id +
        ", geneId=" + geneId +
        ", plantId=" + plantId +
        ", blastEvalue=" + blastEvalue +
        ", hmmEvalue=" + hmmEvalue +
        ", blastOutId=" + blastOutId +
        ", hmmOutIds=" + hmmOutIds +
        "}";
    }
}
