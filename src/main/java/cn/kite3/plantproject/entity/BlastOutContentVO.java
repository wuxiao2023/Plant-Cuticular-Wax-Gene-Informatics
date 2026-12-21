package cn.kite3.plantproject.entity;

/**
 * <p>
 *
 * </p>
 *
 * @author ${author}
 * @since 2022-09-19
 */
public class BlastOutContentVO extends BlastOutContent {

    private String arabidopsis;
    private String minValue3 = "0";
    private String minValue11 = "0";
    private String maxValue11 = "0";
    private String minValue12 = "0";
    private String maxValue12 = "0";
	public String getArabidopsis() {
		return arabidopsis;
	}
	public void setArabidopsis(String arabidopsis) {
		this.arabidopsis = arabidopsis;
	}
	public String getMinValue3() {
		return minValue3;
	}
	public void setMinValue3(String minValue3) {
		this.minValue3 = minValue3;
	}
	public String getMinValue11() {
		return minValue11;
	}
	public void setMinValue11(String minValue11) {
		this.minValue11 = minValue11;
	}
	public String getMaxValue11() {
		return maxValue11;
	}
	public void setMaxValue11(String maxValue11) {
		this.maxValue11 = maxValue11;
	}
	public String getMinValue12() {
		return minValue12;
	}
	public void setMinValue12(String minValue12) {
		this.minValue12 = minValue12;
	}
	public String getMaxValue12() {
		return maxValue12;
	}
	public void setMaxValue12(String maxValue12) {
		this.maxValue12 = maxValue12;
	}
}
