package cn.kite3.plantproject.entity;

/**
 * <p>
 * 
 * </p>
 *
 * @author ${author}
 * @since 2022-09-20
 */
public class HmmOutContentVO extends HmmOutContent {

    private String pfamAccession;
    private String minValue7 = "0";
    private String maxValue7 = "0";
    private String minValue8 = "0";
    private String maxValue8 = "0";
    
	public String getPfamAccession() {
		return pfamAccession;
	}
	public void setPfamAccession(String pfamAccession) {
		this.pfamAccession = pfamAccession;
	}
	public String getMinValue7() {
		return minValue7;
	}
	public void setMinValue7(String minValue7) {
		this.minValue7 = minValue7;
	}
	public String getMaxValue7() {
		return maxValue7;
	}
	public void setMaxValue7(String maxValue7) {
		this.maxValue7 = maxValue7;
	}
	public String getMinValue8() {
		return minValue8;
	}
	public void setMinValue8(String minValue8) {
		this.minValue8 = minValue8;
	}
	public String getMaxValue8() {
		return maxValue8;
	}
	public void setMaxValue8(String maxValue8) {
		this.maxValue8 = maxValue8;
	}
	
}
